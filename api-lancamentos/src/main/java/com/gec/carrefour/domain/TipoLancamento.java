package com.gec.carrefour.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Enumeração do Tipo de Lançamento Financeiro (Crédito ou Débito),
 * alinhada ao indicador CreditDebitIndicator (CRDT/DBIT) do padrão BIAN (Position Keeping).
 */
public enum TipoLancamento {
    CREDITO("CREDITO", "Entrada de Caixa / Crédito"),
    DEBITO("DEBITO", "Saída de Caixa / Débito");

    private final String valor;
    private final String descricao;

    TipoLancamento(String valor, String descricao) {
        this.valor = valor;
        this.descricao = descricao;
    }

    @JsonValue
    public String getValor() {
        return valor;
    }

    public String getDescricao() {
        return descricao;
    }

    @JsonCreator
    public static TipoLancamento fromValor(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (TipoLancamento tipo : values()) {
            if (tipo.valor.equalsIgnoreCase(value.trim())) {
                return tipo;
            }
        }
        throw new IllegalArgumentException("Tipo de lançamento inválido. Deve ser 'CREDITO' ou 'DEBITO': " + value);
    }
}
