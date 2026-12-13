package com.gec.carrefour.controller;

import com.gec.carrefour.dtos.ExtratoResponse;
import com.gec.carrefour.dtos.LancamentoRequest;
import com.gec.carrefour.dtos.LancamentoResponse;
import com.gec.carrefour.dtos.RegistroLancamentoResult;
import com.gec.carrefour.service.LancamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.Objects;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

/**
 * Controller REST unificado para o contexto de Controle de Lançamentos (Position Keeping / Write Side).
 * <p>
 * Provê endpoints operacionais para gravação de lançamentos imutáveis com idempotência estrita
 * e consulta de extrato recente mantido no Hot Tier do Azure Cosmos DB.
 * </p>
 * <p>
 * Princípios de Design e Contratos de API:
 * <ul>
 *   <li><b>POST /v1/lancamentos:</b> Gravação imutável via estratégia Insert-First com validação de Idempotency-Key. Retorna HTTP 201 Created para novas transações e HTTP 200 OK para re-submissões idempotentes.</li>
 *   <li><b>GET /v1/lancamentos:</b> Consulta paginada do diário de lançamentos operacionais no Hot Tier (últimos 365 dias).</li>
 *   <li><b>Segurança & Rastreabilidade:</b> Suporte a cabeçalhos de rastreamento distribuído (X-Correlation-Id).</li>
 * </ul>
 */
@RestController
@RequestMapping("/v1/lancamentos")
@Validated
@Tag(name = "Lançamentos", description = "Gravação idempotente de lançamentos e consulta de extrato recente.")
public class LancamentoController {

    public final int instanceId;
    private final Logger log;
    private final LancamentoService lancamentoService;

    /**
     * <p>DI Constructor.</p>
     */
    public LancamentoController(LancamentoService lancamentoService) {
        this.instanceId = getInstanceId(LancamentoController.class);
        this.log = createLogger(LancamentoController.class);
        this.lancamentoService = Objects.requireNonNull(lancamentoService, "lancamentoService cannot be null");
        log.info("#{}, lancamentoService={}", instanceId, lancamentoService.instanceId);
    }

    /**
     * POST /v1/lancamentos — Registrar Lançamento Financeiro com Idempotência Estrita.
     * <p>
     * Registra uma movimentação financeira individual de crédito ou débito no fluxo de caixa do comerciante.
     * </p>
     *
     * @param idempotencyKey Chave única de transação enviada no cabeçalho (obrigatória).
     * @param correlationId  Identificador opcional de rastreamento distribuído.
     * @param request        Payload de requisição contendo comercianteId, tipoLancamento, valor, moeda e descricao.
     * @return ResponseEntity contendo o LancamentoResponse registrado. Retorna HTTP 201 Created para nova transação ou HTTP 200 OK para re-submissão.
     */
    @PostMapping
    @Operation(
            summary = "Registrar lançamento financeiro",
            description = "Grava um lançamento imutável. Retorna 201 Created para uma nova transação e 200 OK para uma re-submissão idempotente."
    )
    public ResponseEntity<LancamentoResponse> registrarLancamento(
            @RequestHeader("Idempotency-Key") @NotBlank(message = "O cabeçalho Idempotency-Key é obrigatório.") String idempotencyKey,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId,
            @Valid @RequestBody LancamentoRequest request
    ) {
        RegistroLancamentoResult result = lancamentoService.registrarLancamento(request, idempotencyKey);

        HttpHeaders headers = new HttpHeaders();
        if (correlationId != null && !correlationId.isBlank()) {
            headers.add("X-Correlation-Id", correlationId.trim());
        }

        if (result.isNovaTransacao()) {
            URI location = URI.create("/v1/lancamentos/" + result.response().lancamentoId());
            headers.setLocation(location);
            return new ResponseEntity<>(result.response(), headers, HttpStatus.CREATED);
        } else {
            // Re-submissão idempotente (HTTP 200 OK com o registro previamente gravado)
            return new ResponseEntity<>(result.response(), headers, HttpStatus.OK);
        }
    }

    /**
     * GET /v1/lancamentos — Consultar Extrato Operacional Recente (Hot Tier / Até 365 Dias).
     * <p>
     * Retorna o histórico paginado das movimentações financeiras recentes do comerciante.
     * </p>
     *
     * @param comercianteId ID do comerciante (obrigatório).
     * @param dataInicio    Data inicial do período (YYYY-MM-DD).
     * @param dataFim       Data final do período (YYYY-MM-DD).
     * @param pagina        Número da página desejada (default: 1).
     * @param tamanhoPagina Quantidade de itens por página (default: 20, max: 100).
     * @param correlationId Identificador opcional de rastreamento distribuído.
     * @return ResponseEntity contendo o ExtratoResponse paginado.
     */
    @GetMapping
    @Operation(
            summary = "Consultar extrato operacional recente",
            description = "Retorna o histórico paginado de lançamentos do Hot Tier (últimos 365 dias)."
    )
    public ResponseEntity<ExtratoResponse> consultarExtrato(
            @RequestParam @NotBlank(message = "O parâmetro comercianteId é obrigatório.") String comercianteId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "O número da página deve ser maior ou igual a 1.") int pagina,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "O tamanho da página deve ser maior ou igual a 1.") @Max(value = 100, message = "O tamanho da página não pode exceder 100.") int tamanhoPagina,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {

        ExtratoResponse extrato = lancamentoService.consultarExtrato(comercianteId, dataInicio, dataFim, pagina, tamanhoPagina);

        HttpHeaders headers = new HttpHeaders();
        if (correlationId != null && !correlationId.isBlank()) {
            headers.add("X-Correlation-Id", correlationId.trim());
        }
        headers.add("X-Cache-Status", "MISS");

        return ResponseEntity.ok().headers(headers).body(extrato);
    }
}
