package com.gec.carrefour.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gec.carrefour.config.GlobalExceptionHandler;
import com.gec.carrefour.dtos.SaldoConsolidadoResponse;
import com.gec.carrefour.service.SaldoConsolidadoService;
import com.gec.commons.domain.Moeda;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class SaldoConsolidadoControllerTest {

    @Mock
    private SaldoConsolidadoService saldoConsolidadoService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SaldoConsolidadoController controller = new SaldoConsolidadoController(saldoConsolidadoService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private SaldoConsolidadoResponse resposta() {
        return new SaldoConsolidadoResponse("merchant-1", LocalDate.of(2026, 12, 13),
                new BigDecimal("100.00"), new BigDecimal("40.00"), new BigDecimal("60.00"),
                Moeda.BRL, Instant.parse("2026-12-13T12:00:00Z"));
    }

    @Test
    void deveConsultarSaldoComHeaderDeCacheHIT() throws Exception {
        when(saldoConsolidadoService.consultarSaldoConsolidado("merchant-1", LocalDate.of(2026, 12, 13)))
                .thenReturn(resposta());

        mockMvc.perform(get("/v1/saldos/consolidado")
                        .param("comercianteId", "merchant-1")
                        .param("data", "2026-12-13")
                        .header("X-Correlation-Id", " trace-3 "))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-Id", "trace-3"))
                .andExpect(header().string("X-Cache-Status", "HIT"))
                .andExpect(jsonPath("$.comercianteId").value("merchant-1"))
                .andExpect(jsonPath("$.saldoFinal").value(60.00))
                .andExpect(jsonPath("$.moeda").value("BRL"));
    }

    @Test
    void deveRetornar400QuandoDataFalta() throws Exception {
        mockMvc.perform(get("/v1/saldos/consolidado")
                        .param("comercianteId", "merchant-1"))
                .andExpect(status().isBadRequest());
    }
}
