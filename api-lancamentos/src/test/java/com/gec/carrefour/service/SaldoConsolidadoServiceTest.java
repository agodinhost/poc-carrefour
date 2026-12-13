package com.gec.carrefour.service;

import com.gec.carrefour.domain.Moeda;

import com.gec.carrefour.domain.TipoLancamento;
import com.gec.carrefour.dtos.SaldoConsolidadoResponse;
import com.gec.carrefour.repository.SaldoConsolidadoDocument;
import com.gec.carrefour.repository.SaldoConsolidadoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("SaldoConsolidadoService unit tests")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SaldoConsolidadoServiceTest {

    @Mock
    private SaldoConsolidadoRepository saldoRepository;

    @InjectMocks
    private SaldoConsolidadoService service;

    private static final LocalDate DATA = LocalDate.of(2026, 12, 13);

    private SaldoConsolidadoDocument documento(String id) {
        return new SaldoConsolidadoDocument(id, "merchant-1", DATA,
                new BigDecimal("100.00"), new BigDecimal("40.00"),
                new BigDecimal("60.00"), Moeda.BRL, Instant.parse("2026-12-13T12:00:00Z"));
    }

    @Test
    @DisplayName("consultarSaldoConsolidado maps the found document")
    void deveConsultarSaldoExistente() {
        String id = "merchant-1_2026-12-13";
        when(saldoRepository.findByIdAndComercianteId(id, "merchant-1"))
                .thenReturn(Optional.of(documento(id)));

        SaldoConsolidadoResponse resposta = service.consultarSaldoConsolidado("merchant-1", DATA);

        assertThat(resposta.comercianteId()).isEqualTo("merchant-1");
        assertThat(resposta.dataConsolidacao()).isEqualTo(DATA);
        assertThat(resposta.totalCreditos()).isEqualByComparingTo("100.00");
        assertThat(resposta.totalDebitos()).isEqualByComparingTo("40.00");
        assertThat(resposta.saldoFinal()).isEqualByComparingTo("60.00");
        assertThat(resposta.moeda()).isEqualTo(Moeda.BRL);
        assertThat(resposta.ultimaAtualizacao()).isNotNull();
    }

    @Test
    @DisplayName("consultarSaldoConsolidado returns a zeroed balance when not found")
    void deveConsultarSaldoInexistente() {
        when(saldoRepository.findByIdAndComercianteId(any(), any()))
                .thenReturn(Optional.empty());

        SaldoConsolidadoResponse resposta = service.consultarSaldoConsolidado("merchant-1", DATA);

        assertThat(resposta.comercianteId()).isEqualTo("merchant-1");
        assertThat(resposta.dataConsolidacao()).isEqualTo(DATA);
        assertThat(resposta.totalCreditos()).isEqualByComparingTo("0");
        assertThat(resposta.totalDebitos()).isEqualByComparingTo("0");
        assertThat(resposta.saldoFinal()).isEqualByComparingTo("0");
        assertThat(resposta.moeda()).isEqualTo(Moeda.BRL);
        assertThat(resposta.ultimaAtualizacao()).isNotNull();
    }

    @Test
    @DisplayName("atualizarSaldoAssincrono creates a new balance and accumulates operations")
    void deveAtualizarSaldoAssincronoNovo() {
        AtomicReference<SaldoConsolidadoDocument> salvo = new AtomicReference<>();
        when(saldoRepository.findByIdAndComercianteId(any(), any()))
                .thenAnswer(inv -> Optional.ofNullable(salvo.get()));
        when(saldoRepository.save(any(SaldoConsolidadoDocument.class)))
                .thenAnswer(inv -> {
                    SaldoConsolidadoDocument doc = inv.getArgument(0);
                    salvo.set(doc);
                    return doc;
                });

        SaldoConsolidadoResponse primeira = service.atualizarSaldoAssincrono(
                "merchant-1", DATA, TipoLancamento.CREDITO, new BigDecimal("100.50"), null);
        SaldoConsolidadoResponse segunda = service.atualizarSaldoAssincrono(
                "merchant-1", DATA, TipoLancamento.DEBITO, new BigDecimal("30.00"), null);

        assertThat(primeira.totalCreditos()).isEqualByComparingTo("100.50");
        assertThat(primeira.totalDebitos()).isEqualByComparingTo("0");
        assertThat(primeira.saldoFinal()).isEqualByComparingTo("100.50");
        assertThat(segunda.totalCreditos()).isEqualByComparingTo("100.50");
        assertThat(segunda.totalDebitos()).isEqualByComparingTo("30.00");
        assertThat(segunda.saldoFinal()).isEqualByComparingTo("70.50");
        assertThat(segunda.moeda()).isEqualTo(Moeda.BRL);
    }

    @Test
    @DisplayName("atualizarSaldoAssincrono accumulates on an existing document")
    void deveAcumularSobreDocumentoExistente() {
        AtomicReference<SaldoConsolidadoDocument> salvo = new AtomicReference<>(documento("merchant-1_2026-12-13"));
        when(saldoRepository.findByIdAndComercianteId(any(), any()))
                .thenAnswer(inv -> Optional.ofNullable(salvo.get()));
        when(saldoRepository.save(any(SaldoConsolidadoDocument.class)))
                .thenAnswer(inv -> {
                    SaldoConsolidadoDocument doc = inv.getArgument(0);
                    salvo.set(doc);
                    return doc;
                });

        SaldoConsolidadoResponse primeira = service.atualizarSaldoAssincrono(
                "merchant-1", DATA, TipoLancamento.CREDITO, new BigDecimal("10.00"), null);
        SaldoConsolidadoResponse segunda = service.atualizarSaldoAssincrono(
                "merchant-1", DATA, TipoLancamento.DEBITO, new BigDecimal("5.00"), null);

        assertThat(primeira.totalCreditos()).isEqualByComparingTo("110.00");
        assertThat(primeira.saldoFinal()).isEqualByComparingTo("70.00");
        assertThat(segunda.totalCreditos()).isEqualByComparingTo("110.00");
        assertThat(segunda.totalDebitos()).isEqualByComparingTo("45.00");
        assertThat(segunda.saldoFinal()).isEqualByComparingTo("65.00");
        verify(saldoRepository, atLeastOnce()).save(any(SaldoConsolidadoDocument.class));
    }
}
