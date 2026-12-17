package com.gec.commons.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@DisplayName("SaldoConsolidadoDocument persistence mapping")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class SaldoConsolidadoTest {

    private static final LocalDate DATA = LocalDate.of(2026, 12, 13);
    private static final Instant AGORA = Instant.parse("2026-12-13T10:15:30Z");

    private ObjectMapper objectMapper() {
        return JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build();
    }

    private SaldoConsolidado documento() {
        return new SaldoConsolidado("merchant-1_2026-12-13", "merchant-1", DATA,
                new BigDecimal("100.00"), new BigDecimal("40.00"), new BigDecimal("60.00"),
                Moeda.BRL, AGORA);
    }

    @Test
    @DisplayName("the full constructor fills every field")
    void devePreencherTodosOsCampos() {
        SaldoConsolidado doc = documento();

        assertThat(doc.getId()).isEqualTo("merchant-1_2026-12-13");
        assertThat(doc.getComercianteId()).isEqualTo("merchant-1");
        assertThat(doc.getDataConsolidacao()).isEqualTo(DATA);
        assertThat(doc.getTotalCreditos()).isEqualByComparingTo("100.00");
        assertThat(doc.getTotalDebitos()).isEqualByComparingTo("40.00");
        assertThat(doc.getSaldoFinal()).isEqualByComparingTo("60.00");
        assertThat(doc.getMoeda()).isEqualTo(Moeda.BRL);
        assertThat(doc.getUltimaAtualizacao()).isEqualTo(AGORA);
    }

    @Test
    @DisplayName("acumularOperacao adds credits and debits and recalculates the net balance")
    void deveAcumularOperacoes() {
        SaldoConsolidado doc = new SaldoConsolidado();

        doc.acumularOperacao(TipoLancamento.CREDITO, new BigDecimal("100.00"));
        assertThat(doc.getTotalCreditos()).isEqualByComparingTo("100.00");
        assertThat(doc.getSaldoFinal()).isEqualByComparingTo("100.00");
        assertThat(doc.getUltimaAtualizacao()).isNotNull();

        doc.acumularOperacao(TipoLancamento.DEBITO, new BigDecimal("40.00"));
        assertThat(doc.getTotalDebitos()).isEqualByComparingTo("40.00");
        assertThat(doc.getSaldoFinal()).isEqualByComparingTo("60.00");
    }

    @Test
    @DisplayName("acumularOperacao rejects invalid inputs")
    void deveRejeitarOperacaoInvalida() {
        SaldoConsolidado doc = new SaldoConsolidado();

        assertThatThrownBy(() -> doc.acumularOperacao(null, BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> doc.acumularOperacao(TipoLancamento.CREDITO, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> doc.acumularOperacao(TipoLancamento.CREDITO, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> doc.acumularOperacao(TipoLancamento.DEBITO, new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("the full constructor generates the id when it is null")
    void deveGerarIdQuandoNulo() {
        SaldoConsolidado doc = new SaldoConsolidado(null, "merchant-1", DATA,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, Moeda.BRL, AGORA);

        assertThat(doc.getId()).isEqualTo("merchant-1_2026-12-13");
    }

    @Test
    @DisplayName("gerarIdDocumento trims the merchant and rejects nulls")
    void deveGerarIdDeterministico() {
        assertThat(SaldoConsolidado.gerarIdDocumento(" merchant-1 ", DATA))
                .isEqualTo("merchant-1_2026-12-13");

        assertThatThrownBy(() -> SaldoConsolidado.gerarIdDocumento(null, DATA))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> SaldoConsolidado.gerarIdDocumento("merchant-1", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("the no-arg constructor and setters support the SDK round trip")
    void deveSuportarConstrutorVazioESetters() {
        SaldoConsolidado doc = new SaldoConsolidado();

        doc.setId("merchant-2_2026-12-14");
        doc.setComercianteId("merchant-2");
        doc.setDataConsolidacao(DATA.plusDays(1));
        doc.setTotalCreditos(new BigDecimal("5.00"));
        doc.setTotalDebitos(new BigDecimal("2.00"));
        doc.setSaldoFinal(new BigDecimal("3.00"));
        doc.setMoeda(Moeda.USD);
        doc.setUltimaAtualizacao(AGORA);

        assertThat(doc.getId()).isEqualTo("merchant-2_2026-12-14");
        assertThat(doc.getComercianteId()).isEqualTo("merchant-2");
        assertThat(doc.getDataConsolidacao()).isEqualTo(DATA.plusDays(1));
        assertThat(doc.getTotalCreditos()).isEqualByComparingTo("5.00");
        assertThat(doc.getTotalDebitos()).isEqualByComparingTo("2.00");
        assertThat(doc.getSaldoFinal()).isEqualByComparingTo("3.00");
        assertThat(doc.getMoeda()).isEqualTo(Moeda.USD);
        assertThat(doc.getUltimaAtualizacao()).isEqualTo(AGORA);
    }

    @Test
    @DisplayName("serializes with the container field names and ISO dates")
    void deveSerializarParaJsonDoSdk() throws Exception {
        String json = objectMapper().writeValueAsString(documento());

        assertThat(json)
                .contains("\"id\":\"merchant-1_2026-12-13\"")
                .contains("\"comercianteId\":\"merchant-1\"")
                .contains("\"dataConsolidacao\":\"2026-12-13\"")
                .contains("\"moeda\":\"BRL\"")
                .contains("\"ultimaAtualizacao\":\"2026-12-13T10:15:30.000Z\"");
    }

    @Test
    @DisplayName("deserializes a Cosmos DB document back into the class")
    void deveDesserializarDoCosmos() throws Exception {
        String json = """
                {
                  "id": "merchant-2_2026-12-14",
                  "comercianteId": "merchant-2",
                  "dataConsolidacao": "2026-12-14",
                  "totalCreditos": 10.00,
                  "totalDebitos": 4.50,
                  "saldoFinal": 5.50,
                  "moeda": "EUR",
                  "ultimaAtualizacao": "2026-12-13T10:15:30.000Z"
                }
                """;

        SaldoConsolidado doc = objectMapper().readValue(json, SaldoConsolidado.class);

        assertThat(doc.getId()).isEqualTo("merchant-2_2026-12-14");
        assertThat(doc.getComercianteId()).isEqualTo("merchant-2");
        assertThat(doc.getDataConsolidacao()).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(doc.getTotalCreditos()).isEqualByComparingTo("10.00");
        assertThat(doc.getTotalDebitos()).isEqualByComparingTo("4.50");
        assertThat(doc.getSaldoFinal()).isEqualByComparingTo("5.50");
        assertThat(doc.getMoeda()).isEqualTo(Moeda.EUR);
        assertThat(doc.getUltimaAtualizacao()).isEqualTo(AGORA);
    }
}
