package com.gec.carrefour.dtos;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gec.carrefour.domain.Moeda;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * DTO de resposta para a consulta de saldo consolidado diário (GET /v1/saldos/consolidado).
 * <p>
 * Retorna os totais acumulados de créditos, débitos e o saldo líquido apurado no dia civil de referência.
 * </p>
 */
public record SaldoConsolidadoResponse(

        /**
         * Identificador do comerciante (Partition Key).
         */
        @JsonProperty("comercianteId")
        String comercianteId,

        /**
         * Data civil de referência da apuração do saldo (YYYY-MM-DD).
         */
        @JsonProperty("dataConsolidacao")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        LocalDate dataConsolidacao,

        /**
         * Soma total acumulada de lançamentos de Crédito no dia.
         */
        @JsonProperty("totalCreditos")
        BigDecimal totalCreditos,

        /**
         * Soma total acumulada de lançamentos de Débito no dia.
         */
        @JsonProperty("totalDebitos")
        BigDecimal totalDebitos,

        /**
         * Saldo líquido final do dia (totalCreditos - totalDebitos).
         */
        @JsonProperty("saldoFinal")
        BigDecimal saldoFinal,

        /**
         * Moeda oficial da consolidação (ISO 4217).
         */
        @JsonProperty("moeda")
        Moeda moeda,

        /**
         * Timestamp UTC do momento da última atualização do saldo consolidado.
         */
        @JsonProperty("ultimaAtualizacao")
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
        Instant ultimaAtualizacao
) {
}
