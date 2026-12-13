package com.gec.carrefour.repository;

import com.azure.spring.data.cosmos.core.mapping.Container;
import com.azure.spring.data.cosmos.core.mapping.PartitionKey;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gec.carrefour.domain.Moeda;
import com.gec.carrefour.domain.TipoLancamento;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.annotation.Id;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("LancamentoDocument persistence mapping")
class LancamentoDocumentTest {

    private static final Instant DATA = Instant.parse("2026-12-13T10:15:30Z");

    private ObjectMapper objectMapper() {
        return JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build();
    }

    private LancamentoDocument documento() {
        return new LancamentoDocument("idem-1", "merchant-1", TipoLancamento.CREDITO,
                new BigDecimal("100.50"), Moeda.BRL, "venda", DATA);
    }

    @Test
    @DisplayName("is mapped to the Lancamentos container without auto creation")
    void deveEstarMapeadoParaContainerLancamentos() {
        Container container = LancamentoDocument.class.getAnnotation(Container.class);

        assertThat(container).isNotNull();
        assertThat(container.containerName()).isEqualTo("Lancamentos");
        assertThat(container.autoCreateContainer()).isFalse();
    }

    @Test
    @DisplayName("uses id as @Id and comercianteId as @PartitionKey")
    void deveMapearChavePrimariaEParticao() throws Exception {
        Field id = LancamentoDocument.class.getDeclaredField("id");
        Field comercianteId = LancamentoDocument.class.getDeclaredField("comercianteId");

        assertThat(id.getAnnotation(Id.class)).isNotNull();
        assertThat(comercianteId.getAnnotation(PartitionKey.class)).isNotNull();
    }

    @Test
    @DisplayName("the full constructor fills every field")
    void devePreencherTodosOsCampos() {
        LancamentoDocument doc = documento();

        assertThat(doc.getId()).isEqualTo("idem-1");
        assertThat(doc.getComercianteId()).isEqualTo("merchant-1");
        assertThat(doc.getTipoLancamento()).isEqualTo(TipoLancamento.CREDITO);
        assertThat(doc.getValor()).isEqualByComparingTo("100.50");
        assertThat(doc.getMoeda()).isEqualTo(Moeda.BRL);
        assertThat(doc.getDescricao()).isEqualTo("venda");
        assertThat(doc.getDataHoraLancamento()).isEqualTo(DATA);
    }

    @Test
    @DisplayName("the no-arg constructor and setters support the SDK round trip")
    void deveSuportarConstrutorVazioESetters() {
        LancamentoDocument doc = new LancamentoDocument();

        doc.setId("idem-2");
        doc.setComercianteId("merchant-2");
        doc.setTipoLancamento(TipoLancamento.DEBITO);
        doc.setValor(new BigDecimal("7.25"));
        doc.setMoeda(Moeda.USD);
        doc.setDescricao("estorno");
        doc.setDataHoraLancamento(DATA);

        assertThat(doc.getId()).isEqualTo("idem-2");
        assertThat(doc.getComercianteId()).isEqualTo("merchant-2");
        assertThat(doc.getTipoLancamento()).isEqualTo(TipoLancamento.DEBITO);
        assertThat(doc.getValor()).isEqualByComparingTo("7.25");
        assertThat(doc.getMoeda()).isEqualTo(Moeda.USD);
        assertThat(doc.getDescricao()).isEqualTo("estorno");
        assertThat(doc.getDataHoraLancamento()).isEqualTo(DATA);
    }

    @Test
    @DisplayName("serializes with the container field names and ISO enums")
    void deveSerializarParaJsonDoSdk() throws Exception {
        String json = objectMapper().writeValueAsString(documento());

        assertThat(json)
                .contains("\"id\":\"idem-1\"")
                .contains("\"comercianteId\":\"merchant-1\"")
                .contains("\"tipoLancamento\":\"CREDITO\"")
                .contains("\"moeda\":\"BRL\"")
                .contains("\"valor\":100.50")
                .contains("\"dataHoraLancamento\":\"2026-12-13T10:15:30.000Z\"");
    }

    @Test
    @DisplayName("omits null fields because of @JsonInclude(NON_NULL)")
    void deveOmitirCamposNulos() throws Exception {
        LancamentoDocument doc = new LancamentoDocument();
        doc.setId("idem-3");
        doc.setComercianteId("merchant-3");

        String json = objectMapper().writeValueAsString(doc);

        assertThat(json)
                .contains("\"id\":\"idem-3\"")
                .doesNotContain("descricao")
                .doesNotContain("valor")
                .doesNotContain("dataHoraLancamento");
    }

    @Test
    @DisplayName("deserializes a Cosmos DB document back into the class")
    void deveDesserializarDoCosmos() throws Exception {
        String json = """
                {
                  "id": "idem-4",
                  "comercianteId": "merchant-4",
                  "tipoLancamento": "DEBITO",
                  "valor": 12.34,
                  "moeda": "EUR",
                  "descricao": "compra",
                  "dataHoraLancamento": "2026-12-13T10:15:30.000Z"
                }
                """;

        LancamentoDocument doc = objectMapper().readValue(json, LancamentoDocument.class);

        assertThat(doc.getId()).isEqualTo("idem-4");
        assertThat(doc.getComercianteId()).isEqualTo("merchant-4");
        assertThat(doc.getTipoLancamento()).isEqualTo(TipoLancamento.DEBITO);
        assertThat(doc.getValor()).isEqualByComparingTo("12.34");
        assertThat(doc.getMoeda()).isEqualTo(Moeda.EUR);
        assertThat(doc.getDescricao()).isEqualTo("compra");
        assertThat(doc.getDataHoraLancamento()).isEqualTo(DATA);
    }
}
