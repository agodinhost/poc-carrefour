package com.gec.carrefour.dtos;

/**
 * Record utilitário de resultado daoperação de registro de lançamento.
 * <p>
 * Encapsula o DTO de resposta (LancamentoResponse) e um indicador booleano (novaTransacao)
 * que permite ao controller responder HTTP 201 Created para novas inserções ou HTTP 200 OK para re-submissões idempotentes.
 * </p>
 */
public record RegistroLancamentoResult(
        LancamentoResponse response,
        boolean isNovaTransacao
) {
}
