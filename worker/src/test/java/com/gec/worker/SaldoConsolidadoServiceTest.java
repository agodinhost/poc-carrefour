package com.gec.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.azure.cosmos.CosmosException;

import com.gec.commons.domain.Lancamento;
import com.gec.commons.domain.Moeda;
import com.gec.commons.domain.SaldoConsolidado;
import com.gec.commons.domain.TipoLancamento;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.logging.Logger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@DisplayName("worker SaldoConsolidadoService tests")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class SaldoConsolidadoServiceTest {

    private static final Instant DATA = Instant.parse("2026-12-13T10:15:30Z");

    private Logger log;
    private SaldoConsolidadoRepository repository;
    private SaldoConsolidadoService service;

    @BeforeEach
    void setUp() {
        log = Logger.getLogger("test");
        repository = mock(SaldoConsolidadoRepository.class);
        service = new SaldoConsolidadoService(log, repository);
    }

    private Lancamento lancamento(TipoLancamento tipo, String valor) {
        return new Lancamento("idem-1", "merchant-1", tipo, new BigDecimal(valor),
                Moeda.BRL, "venda", DATA);
    }

    private CosmosException cosmosError(int status) {
        CosmosException ex = mock(CosmosException.class);
        when(ex.getStatusCode()).thenReturn(status);
        return ex;
    }

    @Test
    void deveValidarConstrutoresEDadosDoEvento() {
        assertThatThrownBy(() -> new SaldoConsolidadoService(null, repository))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new SaldoConsolidadoService(log, null))
                .isInstanceOf(NullPointerException.class);

        assertThatThrownBy(() -> service.atualizar(null)).isInstanceOf(NullPointerException.class);

        Lancamento semId = lancamento(TipoLancamento.CREDITO, "10.00");
        semId.setId("  ");
        assertThatThrownBy(() -> service.atualizar(semId)).isInstanceOf(IllegalArgumentException.class);

        Lancamento semComerciante = lancamento(TipoLancamento.CREDITO, "10.00");
        semComerciante.setComercianteId(null);
        assertThatThrownBy(() -> service.atualizar(semComerciante)).isInstanceOf(IllegalArgumentException.class);

        Lancamento semValor = lancamento(TipoLancamento.CREDITO, "10.00");
        semValor.setValor(null);
        assertThatThrownBy(() -> service.atualizar(semValor)).isInstanceOf(IllegalArgumentException.class);

        Lancamento valorZero = lancamento(TipoLancamento.CREDITO, "0.00");
        assertThatThrownBy(() -> service.atualizar(valorZero)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deveCriarSaldoNovoComCredito() {
        when(repository.read("merchant-1_2026-12-13", "merchant-1")).thenReturn(Optional.empty());

        SaldoConsolidado saldo = service.atualizar(lancamento(TipoLancamento.CREDITO, "100.50"));

        assertThat(saldo.getId()).isEqualTo("merchant-1_2026-12-13");
        assertThat(saldo.getDataConsolidacao()).isEqualTo(LocalDate.of(2026, 12, 13));
        assertThat(saldo.getTotalCreditos()).isEqualByComparingTo("100.50");
        assertThat(saldo.getTotalDebitos()).isEqualByComparingTo("0");
        assertThat(saldo.getSaldoFinal()).isEqualByComparingTo("100.50");
        assertThat(saldo.getMoeda()).isEqualTo(Moeda.BRL);
        verify(repository).create(saldo);
    }

    @Test
    void deveAtualizarSaldoExistenteComDebito() {
        SaldoConsolidado existente = new SaldoConsolidado("merchant-1_2026-12-13", "merchant-1",
                LocalDate.of(2026, 12, 13), new BigDecimal("100.00"), new BigDecimal("10.00"),
                new BigDecimal("90.00"), Moeda.BRL, DATA);
        when(repository.read("merchant-1_2026-12-13", "merchant-1"))
                .thenReturn(Optional.of(new SaldoConsolidadoRepository.Item(existente, "etag-1")));

        SaldoConsolidado saldo = service.atualizar(lancamento(TipoLancamento.DEBITO, "40.00"));

        assertThat(saldo.getTotalCreditos()).isEqualByComparingTo("100.00");
        assertThat(saldo.getTotalDebitos()).isEqualByComparingTo("50.00");
        assertThat(saldo.getSaldoFinal()).isEqualByComparingTo("50.00");
        verify(repository).replace(saldo, "etag-1");
    }

    @Test
    void deveUsarDataAtualEMoedaBrlQuandoAusentes() {
        when(repository.read(anyString(), anyString())).thenReturn(Optional.empty());
        Lancamento item = lancamento(TipoLancamento.CREDITO, "10.00");
        item.setDataHoraLancamento(null);
        item.setMoeda(null);

        SaldoConsolidado saldo = service.atualizar(item);

        assertThat(saldo.getDataConsolidacao()).isNotNull();
        assertThat(saldo.getMoeda()).isEqualTo(Moeda.BRL);
        verify(repository).create(saldo);
    }

    @Test
    void deveRepetirLeituraAposConflito409() {
        when(repository.read(anyString(), anyString())).thenReturn(Optional.empty());
        CosmosException primeiro409 = cosmosError(409);
        CosmosException segundo409 = cosmosError(409);
        doThrow(primeiro409).doThrow(segundo409).doNothing()
                .when(repository).create(any(SaldoConsolidado.class));

        SaldoConsolidado saldo = service.atualizar(lancamento(TipoLancamento.CREDITO, "10.00"));

        assertThat(saldo.getSaldoFinal()).isEqualByComparingTo("10.00");
        verify(repository, times(3)).create(any(SaldoConsolidado.class));
    }

    @Test
    void deveRepetirLeituraAposConflito412ESerBemSucedido() {
        when(repository.read(anyString(), anyString()))
                .thenAnswer(inv -> Optional.of(new SaldoConsolidadoRepository.Item(
                        new SaldoConsolidado("merchant-1_2026-12-13", "merchant-1",
                                LocalDate.of(2026, 12, 13), new BigDecimal("5.00"), BigDecimal.ZERO,
                                new BigDecimal("5.00"), Moeda.BRL, DATA), "etag-1")));
        doThrow(cosmosError(412)).doNothing()
                .when(repository).replace(any(SaldoConsolidado.class), anyString());

        SaldoConsolidado saldo = service.atualizar(lancamento(TipoLancamento.DEBITO, "2.00"));

        assertThat(saldo.getTotalDebitos()).isEqualByComparingTo("2.00");
        assertThat(saldo.getSaldoFinal()).isEqualByComparingTo("3.00");
        verify(repository, times(2)).replace(any(SaldoConsolidado.class), anyString());
    }

    @Test
    void deveFalharAposEsgotarTentativas() {
        when(repository.read(anyString(), anyString())).thenReturn(Optional.empty());
        doThrow(cosmosError(409)).when(repository).create(any(SaldoConsolidado.class));

        assertThatThrownBy(() -> service.atualizar(lancamento(TipoLancamento.CREDITO, "10.00")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("5 attempts");
    }

    @Test
    void erroInesperadoDoCosmosDeveSerRepassado() {
        when(repository.read(anyString(), anyString())).thenReturn(Optional.empty());
        CosmosException erro = cosmosError(500);
        doThrow(erro).when(repository).create(any(SaldoConsolidado.class));

        assertThatThrownBy(() -> service.atualizar(lancamento(TipoLancamento.CREDITO, "10.00")))
                .isSameAs(erro);
    }

    @Test
    void parseDeveLerJsonDeLancamento() throws Exception {
        String json = "{\"id\":\"idem-9\",\"comercianteId\":\"merchant-9\",\"tipoLancamento\":\"DEBITO\"," +
                "\"valor\":12.34,\"moeda\":\"USD\",\"descricao\":\"compra\"," +
                "\"dataHoraLancamento\":\"2026-12-13T10:15:30.000Z\"}";

        Lancamento item = SaldoConsolidadoService.parse(json);

        assertThat(item.getId()).isEqualTo("idem-9");
        assertThat(item.getTipoLancamento()).isEqualTo(TipoLancamento.DEBITO);
        assertThat(item.getValor()).isEqualByComparingTo("12.34");
        assertThat(item.getMoeda()).isEqualTo(Moeda.USD);
    }

    @Test
    void parseDeveFalharComJsonInvalido() {
        assertThatThrownBy(() -> SaldoConsolidadoService.parse("{invalid}"))
                .isInstanceOf(IOException.class);
    }

    @Test
    void deveCapturarDadosDoSaldoRetornado() {
        when(repository.read(anyString(), anyString())).thenReturn(Optional.empty());
        ArgumentCaptor<SaldoConsolidado> captor = ArgumentCaptor.forClass(SaldoConsolidado.class);

        service.atualizar(lancamento(TipoLancamento.CREDITO, "1.00"));

        verify(repository).create(captor.capture());
        assertThat(captor.getValue().getComercianteId()).isEqualTo("merchant-1");
        verify(repository, never()).replace(any(), anyString());
    }
}
