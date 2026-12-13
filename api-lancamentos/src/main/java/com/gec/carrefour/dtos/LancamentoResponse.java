package com.gec.carrefour.dtos;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gec.carrefour.domain.Moeda;
import com.gec.carrefour.domain.TipoLancamento;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * DTO de resposta para o registro individual e consulta de lançamentos (POST/GET /v1/lancamentos).
 * <p>
 * Implementado como Record do Java 21 (100% imutável) e serializável via Jackson JSON.
 * </p>
 */
public record LancamentoResponse(

        /**
         * Identificador único do lançamento.
         */
        @JsonProperty("lancamentoId")
        String lancamentoId,

        /**
         * Identificador do comerciante (Partition Key).
         */
        @JsonProperty("comercianteId")
        String comercianteId,

        /**
         * Chave de Idempotência enviada pelo cliente no cabeçalho da requisição.
         */
        @JsonProperty("chaveIdempotencia")
        String chaveIdempotencia,

        /**
         * Tipo de lançamento (CREDITO ou DEBITO).
         */
        @JsonProperty("tipoLancamento")
        TipoLancamento tipoLancamento,

        /**
         * Valor monetário da movimentação.
         */
        @JsonProperty("valor")
        BigDecimal valor,

        /**
         * Moeda da transação (ISO 4217).
         */
        @JsonProperty("moeda")
        Moeda moeda,

        /**
         * Descrição ou histórico do lançamento.
         */
        @JsonProperty("descricao")
        String descricao,

        /**
         * Data e hora UTC do registro do lançamento formatado em padrão ISO 8601 UTC.
         */
        @JsonProperty("dataHoraLancamento")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
        Instant dataHoraLancamento
) {
}
