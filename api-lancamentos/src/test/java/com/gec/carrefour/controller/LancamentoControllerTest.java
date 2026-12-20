package com.gec.carrefour.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gec.carrefour.config.CorrelationIdFilter;
import com.gec.carrefour.config.GlobalExceptionHandler;
import com.gec.carrefour.dtos.ExtratoResponse;
import com.gec.carrefour.dtos.LancamentoRequest;
import com.gec.carrefour.dtos.LancamentoResponse;
import com.gec.carrefour.service.LancamentoService;
import com.gec.commons.domain.Moeda;
import com.gec.commons.domain.TipoLancamento;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@ExtendWith(MockitoExtension.class)
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class LancamentoControllerTest {

    private final ObjectMapper objectMapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();
    @Mock
    private LancamentoService lancamentoService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LancamentoController controller = new LancamentoController(lancamentoService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .addFilters(new CorrelationIdFilter())
                .build();
    }

    private LancamentoResponse resposta() {
        return new LancamentoResponse("idem-1", "merchant-1", "idem-1",
                TipoLancamento.CREDITO,
                new BigDecimal("100.50"), Moeda.BRL,
                "venda", Instant.parse("2026-12-13T10:15:30Z"));
    }

    private ExtratoResponse extrato() {
        LancamentoResponse item = resposta();
        return new ExtratoResponse(1, 20, 1, 1, List.of(item));
    }

    @Test
    void deveCriarLancamentoNovaComRetorno201() throws Exception {
        when(lancamentoService.registrarLancamento(
                org.mockito.ArgumentMatchers.any(LancamentoRequest.class), eq("idem-1")))
                .thenReturn(resposta());

        mockMvc.perform(post("/v1/lancamentos")
                        .header("Idempotency-Key", "idem-1")
                        .header("X-Correlation-Id", " trace-9 ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comercianteId\":\"merchant-1\",\"tipoLancamento\":\"CREDITO\",\"valor\":100.50,\"moeda\":\"BRL\",\"descricao\":\"venda\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/v1/lancamentos/idem-1"))
                .andExpect(header().string("X-Correlation-Id", "trace-9"))
                .andExpect(jsonPath("$.lancamentoId").value("idem-1"))
                .andExpect(jsonPath("$.descricao").value("venda"));
    }

    //    @Test
    //    void deveRetornar409ParaResubmissaoIdempotente() throws Exception {
    //        when(lancamentoService.registrarLancamento(
    //                org.mockito.ArgumentMatchers.any(LancamentoRequest.class), eq("idem-1")))
    //                .thenReturn(resposta());
    //
    //        mockMvc.perform(post("/v1/lancamentos")
    //                        .header("Idempotency-Key", "idem-1")
    //                        .contentType(MediaType.APPLICATION_JSON)
    //                        .content("{\"comercianteId\":\"merchant-1\",\"tipoLancamento\":\"CREDITO\",\"valor\":100.50,\"moeda\":\"BRL\",\"descricao\":\"venda\"}"))
    //                .andExpect(status().isConflict())
    //                .andExpect(jsonPath("$.lancamentoId").value("idem-1"));
    //    }

    @Test
    void deveRetornar400QuandoIdempotencyKeyFalta() throws Exception {
        mockMvc.perform(post("/v1/lancamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comercianteId\":\"merchant-1\",\"tipoLancamento\":\"CREDITO\",\"valor\":100.50,\"moeda\":\"BRL\",\"descricao\":\"venda\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveConsultarExtratoComHeadersDeCache() throws Exception {
        when(lancamentoService.consultarExtrato("merchant-1",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), 1, 20))
                .thenReturn(extrato());

        mockMvc.perform(get("/v1/lancamentos")
                        .param("comercianteId", "merchant-1")
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-31")
                        .header("X-Correlation-Id", " trace-7 "))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-Id", "trace-7"))
                .andExpect(header().string("X-Cache-Status", "MISS"))
                .andExpect(jsonPath("$.pagina").value(1))
                .andExpect(jsonPath("$.totalRegistros").value(1))
                .andExpect(jsonPath("$.itens[0].lancamentoId").value("idem-1"));
    }

    @Test
    void deveRetornar400QuandoTipoLancamentoEnumInvalido() throws Exception {
        mockMvc.perform(post("/v1/lancamentos")
                        .header("Idempotency-Key", "idem-1")
                        .header("X-Correlation-Id", "trace-err")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comercianteId\":\"merchant-1\",\"tipoLancamento\":\"TRANSFERENCIA\",\"valor\":100.50,\"moeda\":\"BRL\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid JSON document"))
                .andExpect(jsonPath("$.detail").value(containsString("TRANSFERENCIA")))
                .andExpect(jsonPath("$.detail").value(containsString("CREDITO, DEBITO")))
                .andExpect(jsonPath("$.properties.correlationId").value("trace-err"));
    }

    @Test
    void deveRetornar400QuandoParametroComercianteIdFalta() throws Exception {
        mockMvc.perform(get("/v1/lancamentos")
                        .param("dataInicio", "2026-12-01")
                        .param("dataFim", "2026-12-31"))
                .andExpect(status().isBadRequest());
    }
}
