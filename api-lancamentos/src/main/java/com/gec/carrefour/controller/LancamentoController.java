package com.gec.carrefour.controller;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import com.gec.carrefour.dtos.ExtratoResponse;
import com.gec.carrefour.dtos.LancamentoRequest;
import com.gec.carrefour.dtos.LancamentoResponse;
import com.gec.carrefour.service.LancamentoService;
import com.gec.commons.XDateBR;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.time.LocalDate;
import java.util.Objects;
import org.slf4j.Logger;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller REST unificado para o contexto de Controle de Lançamentos (Position Keeping / Write Side).
 * <p>
 * Provê endpoints operacionais para gravação de lançamentos imutáveis com idempotência estrita
 * e consulta de extrato recente mantido no Hot Tier do Azure Cosmos DB.
 * </p>
 * <p>
 * Princípios de Design e Contratos de API:
 * <ul>
 *   <li><b>POST /v1/lancamentos:</b> Gravação imutável via estratégia Insert-First com validação de Idempotency-Key.
 *       Retorna HTTP 201 Created para novas transações e HTTP 409 CONFLIC para re-submissões idempotentes.</li>
 *   <li><b>GET /v1/lancamentos:</b> Consulta paginada do diário de lançamentos operacionais no Hot Tier (últimos 365 dias).</li>
 *   <li><b>Segurança & Rastreabilidade:</b> Suporte a cabeçalhos de rastreamento distribuído (X-Correlation-Id).</li>
 * </ul>
 */
@RestController
@RequestMapping("/v1/lancamentos")
@Validated
@Tag(name = "Lançamentos", description = "Gravação idempotente de lançamentos e consulta de extrato recente.")
public class LancamentoController {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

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
     * @return ResponseEntity contendo o LancamentoResponse registrado. Retorna HTTP 201 Created para nova transação ou HTTP 409 CONFLICT para re-submissão.
     */
    @PostMapping
    @Operation(
            summary = "Registrar lançamento financeiro",
            description = "Grava um lançamento imutável. Retorna 201 Created para uma nova transação e 409 CONFLICT para uma re-submissão idempotente."
    )
    public ResponseEntity<LancamentoResponse> registrarLancamento(
            @RequestHeader("Idempotency-Key") @NotBlank(message = "O cabeçalho Idempotency-Key é obrigatório.") String idempotencyKey,
            @RequestHeader(value = CORRELATION_ID_HEADER, required = false) String correlationId,
            @Valid @RequestBody LancamentoRequest request
    ) {
        LancamentoResponse result = lancamentoService.registrarLancamento(request, idempotencyKey);

        HttpHeaders headers = new HttpHeaders();
        if (correlationId != null && !correlationId.isBlank()) {
            headers.add(CORRELATION_ID_HEADER, correlationId.trim());
        }

        URI location = URI.create("/v1/lancamentos/" + result.lancamentoId());
        headers.setLocation(location);
        return new ResponseEntity<>(result, headers, HttpStatus.CREATED);
    }

    /**
     * GET /v1/lancamentos — Consultar Extrato Operacional Recente (Hot Tier / Até 365 Dias).
     * <p>
     * Retorna o histórico paginado das movimentações financeiras recentes do comerciante.
     * </p>
     *
     * @param comercianteId ID do comerciante (obrigatório).
     * @param dataInicio    Data inicial do período (dd/MM/yyyy).
     * @param dataFim       Data final do período (dd/MM/yyyy).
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
            @RequestParam String dataInicio,
            @RequestParam String dataFim,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "O número da página deve ser maior ou igual a 1.") int pagina,
            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "O tamanho da página deve ser maior ou igual a 1.")
            @Max(value = 100, message = "O tamanho da página não pode exceder 100.")
            int tamanhoPagina,
            @RequestHeader(value = CORRELATION_ID_HEADER, required = false) String correlationId
    ) {
        LocalDate inicio = XDateBR.parse(dataInicio, "dataInicio");
        LocalDate fim = XDateBR.parse(dataFim, "dataFim");

        ExtratoResponse extrato = lancamentoService.consultarExtrato(comercianteId, inicio, fim, pagina, tamanhoPagina);

        HttpHeaders headers = new HttpHeaders();
        if (correlationId != null && !correlationId.isBlank()) {
            headers.add(CORRELATION_ID_HEADER, correlationId.trim());
        }
        headers.add("X-Cache-Status", "MISS");

        return ResponseEntity.ok().headers(headers).body(extrato);
    }
}
