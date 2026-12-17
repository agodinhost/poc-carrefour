package com.gec.worker;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.gec.commons.domain.Lancamento;
import com.gec.commons.domain.Moeda;
import com.gec.commons.domain.SaldoConsolidado;
import com.gec.commons.domain.TipoLancamento;

import com.microsoft.azure.functions.ExecutionContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.logging.Logger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

@DisplayName("LancamentoEventsFunction tests")
class LancamentoEventsFunctionTest {

    private ExecutionContext context;
    private final LancamentoEventsFunction function = new LancamentoEventsFunction();

    @BeforeEach
    void setUp() {
        context = mock(ExecutionContext.class);
        when(context.getLogger()).thenReturn(Logger.getLogger("test-function"));
        when(context.getInvocationId()).thenReturn("inv-1");
    }

    private Lancamento item() {
        return new Lancamento("idem-1", "merchant-1", TipoLancamento.CREDITO,
                new BigDecimal("10.00"), Moeda.BRL, "venda", Instant.parse("2026-12-13T10:15:30Z"));
    }

    private SaldoConsolidado saldo() {
        return new SaldoConsolidado("merchant-1_2026-12-13", "merchant-1", LocalDate.of(2026, 12, 13),
                new BigDecimal("10.00"), BigDecimal.ZERO, new BigDecimal("10.00"),
                Moeda.BRL, Instant.now());
    }

    @Test
    void mensagemNulaOuVaziaDeveSerIgnorada() {
        function.run(null, context);
        function.run("   ", context);
    }

    @Test
    void eventoValidoDeveAtualizarSaldo() throws Exception {
        Lancamento lancamento = item();
        SaldoConsolidadoService service = mock(SaldoConsolidadoService.class);
        when(service.atualizar(lancamento)).thenReturn(saldo());

        try (MockedStatic<SaldoConsolidadoService> mocked = mockStatic(SaldoConsolidadoService.class)) {
            mocked.when(() -> SaldoConsolidadoService.parse(anyString())).thenReturn(lancamento);
            mocked.when(() -> SaldoConsolidadoService.create(any(Logger.class))).thenReturn(service);

            function.run("{\"id\":\"idem-1\"}", context);
        }

        verify(service).atualizar(lancamento);
    }

    @Test
    void falhaNoProcessamentoDeveLancarIllegalStateException() throws Exception {
        try (MockedStatic<SaldoConsolidadoService> mocked = mockStatic(SaldoConsolidadoService.class)) {
            mocked.when(() -> SaldoConsolidadoService.parse(anyString()))
                    .thenThrow(new java.io.IOException("json inválido"));

            assertThatThrownBy(() -> function.run("{invalid}", context))
                    .isInstanceOf(IllegalStateException.class)
                    .hasCauseInstanceOf(java.io.IOException.class);
        }
    }

    @Test
    void falhaAoAtualizarSaldoDeveLancarIllegalStateException() throws Exception {
        Lancamento lancamento = item();
        SaldoConsolidadoService service = mock(SaldoConsolidadoService.class);
        when(service.atualizar(lancamento)).thenThrow(new RuntimeException("cosmos"));

        try (MockedStatic<SaldoConsolidadoService> mocked = mockStatic(SaldoConsolidadoService.class)) {
            mocked.when(() -> SaldoConsolidadoService.parse(anyString())).thenReturn(lancamento);
            mocked.when(() -> SaldoConsolidadoService.create(any(Logger.class))).thenReturn(service);

            assertThatThrownBy(() -> function.run("{}", context))
                    .isInstanceOf(IllegalStateException.class)
                    .hasCauseInstanceOf(RuntimeException.class);
        }
    }
}
