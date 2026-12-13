package com.gec.carrefour.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Enumeração de Moedas em conformidade com a norma ISO 4217 e o padrão BIAN (ActiveCurrencyAndAmount).
 */
public enum Moeda {
    BRL("BRL", "Real Brasileiro"),
    USD("USD", "Dólar Americano"),
    EUR("EUR", "Euro");

    private final String codigo;
    private final String descricao;

    Moeda(String codigo, String descricao) {
        this.codigo = codigo;
        this.descricao = descricao;
    }

    @JsonValue
    public String getCodigo() {
        return codigo;
    }

    public String getDescricao() {
        return descricao;
    }

    @JsonCreator
    public static Moeda fromCodigo(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (Moeda m : values()) {
            if (m.codigo.equalsIgnoreCase(value.trim())) {
                return m;
            }
        }
        throw new IllegalArgumentException("Código de moeda inválido conforme ISO 4217: " + value);
    }
}
