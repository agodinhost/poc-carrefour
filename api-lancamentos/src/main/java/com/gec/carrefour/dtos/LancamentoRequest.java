package com.gec.carrefour.dtos;

import com.gec.commons.domain.Moeda;
import com.gec.commons.domain.TipoLancamento;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTO de requisição para registro de novo lançamento financeiro (POST /v1/lancamentos).
 * <p>
 * Implementado como Record do Java 21 (100% imutável) e anotado com Jakarta Bean Validation
 * para garantir a integridade dos dados no ponto de entrada da API.
 * </p>
 */
public record LancamentoRequest(

        /**
         * Identificador do comerciante (Merchant ID).
         * Campo obrigatório e limitado a 100 caracteres.
         */
        @NotBlank(message = "O ID do comerciante (comercianteId) é obrigatório.")
        @Size(max = 100, message = "O ID do comerciante não pode exceder 100 caracteres.")
        @JsonProperty("comercianteId")
        String comercianteId,

        /**
         * Tipo da operação financeira (CREDITO ou DEBITO).
         * Campo obrigatório.
         */
        @NotNull(message = "O tipo de lançamento (CREDITO ou DEBITO) é obrigatório.")
        @JsonProperty("tipoLancamento")
        TipoLancamento tipoLancamento,

        /**
         * Valor monetário da transação.
         * Deve ser maior ou igual a 0.01 e possuir no máximo 13 dígitos inteiros e 2 casas decimais.
         */
        @NotNull(message = "O valor da transação é obrigatório.")
        @DecimalMin(value = "0.01", message = "O valor do lançamento deve ser maior que zero (mínimo 0.01).")
        @Digits(integer = 13, fraction = 2, message = "O valor deve ter no máximo 13 dígitos inteiros e 2 casas decimais.")
        @JsonProperty("valor")
        BigDecimal valor,

        /**
         * Código da moeda segundo a ISO 4217 (ex: BRL).
         * Campo obrigatório.
         */
        @NotNull(message = "A moeda é obrigatória (ex: BRL).")
        @JsonProperty("moeda")
        Moeda moeda,

        /**
         * Descrição opcional ou histórico descritivo da movimentação.
         * Limitado a 255 caracteres.
         */
        @Size(max = 255, message = "A descrição não pode exceder 255 caracteres.")
        @JsonProperty("descricao")
        String descricao
) {
}
