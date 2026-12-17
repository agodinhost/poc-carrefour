package com.gec.carrefour.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.azure.cosmos.CosmosException;

import com.gec.carrefour.dtos.ExtratoResponse;
import com.gec.carrefour.dtos.LancamentoRequest;
import com.gec.carrefour.dtos.LancamentoResponse;
import com.gec.carrefour.repository.LancamentoRepository;
import com.gec.commons.domain.Lancamento;
import com.gec.commons.domain.Moeda;
import com.gec.commons.domain.TipoLancamento;
import com.gec.commons.exceptions.RecursoNaoEncontradoException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@DisplayName("LancamentoService unit tests")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class LancamentoServiceTest {

    @Mock
    private LancamentoRepository lancamentoRepository;

    @InjectMocks
    private LancamentoService service;

    private static final Instant DATA = Instant.parse("2026-12-13T10:15:30Z");

    private LancamentoRequest request() {
        return new LancamentoRequest("merchant-1", TipoLancamento.CREDITO,
                new BigDecimal("100.50"), Moeda.BRL, "venda");
    }

    private Lancamento documento(String id, String comercianteId, String descricao) {
        return new Lancamento(id, comercianteId, TipoLancamento.CREDITO,
                new BigDecimal("100.50"), Moeda.BRL, descricao, DATA);
    }

    @Test
    @DisplayName("registrarLancamento saves a new document and flags a new transaction")
    void deveRegistrarNovoLancamento() {
        when(lancamentoRepository.save(any(Lancamento.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        LancamentoResponse response = service.registrarLancamento(request(), "idem-1");

        assertThat(response.lancamentoId()).isEqualTo("idem-1");
        assertThat(response.chaveIdempotencia()).isEqualTo("idem-1");
        assertThat(response.comercianteId()).isEqualTo("merchant-1");
        assertThat(response.tipoLancamento()).isEqualTo(TipoLancamento.CREDITO);
        assertThat(response.valor()).isEqualByComparingTo("100.50");
        assertThat(response.moeda()).isEqualTo(Moeda.BRL);
        assertThat(response.descricao()).isEqualTo("venda");
        assertThat(response.dataHoraLancamento()).isNotNull();

        ArgumentCaptor<Lancamento> captor = ArgumentCaptor.forClass(Lancamento.class);
        verify(lancamentoRepository).save(captor.capture());
        Lancamento salvo = captor.getValue();
        assertThat(salvo.getId()).isEqualTo("idem-1");
        assertThat(salvo.getComercianteId()).isEqualTo("merchant-1");
        assertThat(salvo.getTipoLancamento()).isEqualTo(TipoLancamento.CREDITO);
        assertThat(salvo.getValor()).isEqualByComparingTo("100.50");
        assertThat(salvo.getMoeda()).isEqualTo(Moeda.BRL);
        assertThat(salvo.getDescricao()).isEqualTo("venda");
        assertThat(salvo.getDataHoraLancamento()).isNotNull();
    }

    //    @Test
    //    @DisplayName("a 409 conflict recovers the existing document and flags a resubmission")
    //    void deveRecuperarLancamentoExistenteViaConflito409() {
    //        CosmosException excecao = mock(CosmosException.class);
    //        when(excecao.getStatusCode()).thenReturn(409);
    //        when(lancamentoRepository.save(any(Lancamento.class))).thenThrow(excecao);
    //
    //        Lancamento existente = documento("idem-1", "merchant-1", "venda original");
    //        when(lancamentoRepository.findByIdAndComercianteId("idem-1", "merchant-1"))
    //                .thenReturn(Optional.of(existente));
    //
    //        RegistroLancamentoResult result = service.registrarLancamento(request(), "idem-1");
    //
    //        assertThat(result.isNovaTransacao()).isFalse();
    //        assertThat(result.response().descricao()).isEqualTo("venda original");
    //        assertThat(result.response().lancamentoId()).isEqualTo("idem-1");
    //    }
    //
    //    @Test
    //    @DisplayName("a 409 conflict without a found document throws RecursoNaoEncontradoException")
    //    void deveLancarRecursoNaoEncontradoApos409() {
    //        CosmosException excecao = mock(CosmosException.class);
    //        when(excecao.getStatusCode()).thenReturn(409);
    //        when(lancamentoRepository.save(any(Lancamento.class))).thenThrow(excecao);
    //        when(lancamentoRepository.findByIdAndComercianteId("idem-1", "merchant-1"))
    //                .thenReturn(Optional.empty());
    //
    //        assertThatThrownBy(() -> service.registrarLancamento(request(), "idem-1"))
    //                .isInstanceOf(RecursoNaoEncontradoException.class);
    //    }

    @Test
    @DisplayName("a 409 conflict throws IdempotenciaConflitoException")
    void deveTraduzirConflito409() {
        CosmosException excecao = mock(CosmosException.class);
        when(excecao.getStatusCode()).thenReturn(409);
        when(lancamentoRepository.save(any(Lancamento.class))).thenThrow(excecao);

        assertThatThrownBy(() -> service.registrarLancamento(request(), "idem-1"))
                .isInstanceOf(com.gec.commons.exceptions.IdempotenciaConflitoException.class);
    }

    @Test
    @DisplayName("descricao null is saved as an empty string")
    void deveAceitarDescricaoNula() {
        when(lancamentoRepository.save(any(Lancamento.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        LancamentoRequest request = new LancamentoRequest("merchant-1", TipoLancamento.CREDITO,
                new BigDecimal("1.00"), Moeda.BRL, null);

        LancamentoResponse response = service.registrarLancamento(request, " idem-2 ");

        assertThat(response.descricao()).isEmpty();
        assertThat(response.lancamentoId()).isEqualTo("idem-2");
    }

    @Test
    @DisplayName("invalid business fields throw RegraNegocioException")
    void deveValidarRegrasDeNegocio() {
        LancamentoRequest valido = request();

        assertThatThrownBy(() -> service.registrarLancamento(valido, null))
                .isInstanceOf(com.gec.commons.exceptions.RegraNegocioException.class);
        assertThatThrownBy(() -> service.registrarLancamento(valido, "  "))
                .isInstanceOf(com.gec.commons.exceptions.RegraNegocioException.class);
        assertThatThrownBy(() -> service.registrarLancamento(
                new LancamentoRequest(" ", TipoLancamento.CREDITO, BigDecimal.ONE, Moeda.BRL, "d"), "k"))
                .isInstanceOf(com.gec.commons.exceptions.RegraNegocioException.class);
        assertThatThrownBy(() -> service.registrarLancamento(
                new LancamentoRequest("m", null, BigDecimal.ONE, Moeda.BRL, "d"), "k"))
                .isInstanceOf(com.gec.commons.exceptions.RegraNegocioException.class);
        assertThatThrownBy(() -> service.registrarLancamento(
                new LancamentoRequest("m", TipoLancamento.CREDITO, BigDecimal.ZERO, Moeda.BRL, "d"), "k"))
                .isInstanceOf(com.gec.commons.exceptions.RegraNegocioException.class);
        assertThatThrownBy(() -> service.registrarLancamento(
                new LancamentoRequest("m", TipoLancamento.CREDITO, null, Moeda.BRL, "d"), "k"))
                .isInstanceOf(com.gec.commons.exceptions.RegraNegocioException.class);
        assertThatThrownBy(() -> service.registrarLancamento(
                new LancamentoRequest("m", TipoLancamento.CREDITO, BigDecimal.ONE, null, "d"), "k"))
                .isInstanceOf(com.gec.commons.exceptions.RegraNegocioException.class);
    }

    @Test
    @DisplayName("a Cosmos error with another status is rethrown")
    void deveRepassarOutrosErrosDeCosmos() {
        CosmosException excecao = mock(CosmosException.class);
        when(excecao.getStatusCode()).thenReturn(500);
        when(lancamentoRepository.save(any(Lancamento.class))).thenThrow(excecao);

        assertThatThrownBy(() -> service.registrarLancamento(request(), "idem-1"))
                .isInstanceOf(CosmosException.class);

        verify(lancamentoRepository, never()).findByIdAndComercianteId(any(), any());
    }

    @Test
    @DisplayName("consultarExtrato maps the page to the ExtratoResponse")
    void deveConsultarExtrato() {
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 31);

        List<Lancamento> conteudo = List.of(
                documento("idem-1", "merchant-1", "primeiro"),
                documento("idem-2", "merchant-1", "segundo"));
        org.springframework.data.domain.Page<Lancamento> page =
                new org.springframework.data.domain.PageImpl<>(conteudo,
                        org.springframework.data.domain.PageRequest.of(0, 20), 2);

        when(lancamentoRepository.findByComercianteIdAndDataHoraLancamentoBetween(
                eq("merchant-1"), any(Instant.class), any(Instant.class),
                eq(org.springframework.data.domain.PageRequest.of(0, 20))))
                .thenReturn(page);

        ExtratoResponse extrato = service.consultarExtrato("merchant-1", inicio, fim, 1, 20);

        assertThat(extrato.pagina()).isEqualTo(1);
        assertThat(extrato.tamanhoPagina()).isEqualTo(20);
        assertThat(extrato.totalPaginas()).isEqualTo(1);
        assertThat(extrato.totalRegistros()).isEqualTo(2);
        assertThat(extrato.itens()).hasSize(2);
        assertThat(extrato.itens())
                .extracting(LancamentoResponse::lancamentoId)
                .containsExactly("idem-1", "idem-2");
        assertThat(extrato.itens())
                .extracting(LancamentoResponse::descricao)
                .containsExactly("primeiro", "segundo");
    }

    @Test
    @DisplayName("consultarExtrato builds the UTC instant window from the dates")
    void deveConstruirJanelaDeDatasCorreta() {
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 31);
        org.springframework.data.domain.Page<Lancamento> vazio =
                new org.springframework.data.domain.PageImpl<>(List.of(), org.springframework.data.domain.PageRequest.of(0, 20), 0);
        when(lancamentoRepository.findByComercianteIdAndDataHoraLancamentoBetween(
                any(), any(Instant.class), any(Instant.class), any()))
                .thenReturn(vazio);

        service.consultarExtrato("merchant-1", inicio, fim, 2, 50);

        org.mockito.ArgumentCaptor<Instant> captorInicio = org.mockito.ArgumentCaptor.forClass(Instant.class);
        org.mockito.ArgumentCaptor<Instant> captorFim = org.mockito.ArgumentCaptor.forClass(Instant.class);
        verify(lancamentoRepository).findByComercianteIdAndDataHoraLancamentoBetween(
                any(), captorInicio.capture(), captorFim.capture(), any());

        assertThat(captorInicio.getValue())
                .isEqualTo(inicio.atStartOfDay(ZoneOffset.UTC).toInstant());
        assertThat(captorFim.getValue())
                .isEqualTo(fim.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1));
    }
}
