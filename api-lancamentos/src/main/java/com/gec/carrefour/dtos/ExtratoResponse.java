package com.gec.carrefour.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * DTO de resposta paginada para a consulta de extrato operacional (GET /v1/lancamentos).
 * <p>
 * Garante imutabilidade profunda realizando cópia defensiva da lista de itens no construtor compacto.
 * </p>
 */
public record ExtratoResponse(

        /**
         * Número da página atual (iniciando em 1).
         */
        @JsonProperty("pagina")
        int pagina,

        /**
         * Quantidade de registros por página.
         */
        @JsonProperty("tamanhoPagina")
        int tamanhoPagina,

        /**
         * Total de páginas disponíveis no filtro informado.
         */
        @JsonProperty("totalPaginas")
        int totalPaginas,

        /**
         * Total de registros encontrados.
         */
        @JsonProperty("totalRegistros")
        long totalRegistros,

        /**
         * Lista de lançamentos pertencentes à página atual.
         */
        @JsonProperty("itens")
        List<LancamentoResponse> itens
) {
    /**
     * Construtor compacto para garantir imutabilidade profunda da lista de itens.
     */
    public ExtratoResponse {
        itens = (itens != null) ? List.copyOf(itens) : List.of();
    }
}
