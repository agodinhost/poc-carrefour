package com.gec.carrefour.controller;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import com.gec.carrefour.dtos.SaldoConsolidadoResponse;
import com.gec.carrefour.service.SaldoConsolidadoService;
import com.gec.commons.XDateBR;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Objects;
import jakarta.validation.constraints.NotBlank;

/**
 * Controller REST para o contexto de Saldo Consolidado Diário (Financial Accounting / Read Side).
 * <p>
 * Otimizado para alta volumetria (suportando até 50 req/s com latência inferior a 10ms)
 * através de Point Reads diretos no container SaldosDiarios do Azure Cosmos DB.
 * </p>
 */
@RestController
@RequestMapping("/v1/saldos")
@Validated
@Tag(name = "Saldos", description = "Consulta do saldo diário consolidado do comerciante.")
public class SaldoConsolidadoController {

    public final int instanceId;
    private final Logger log;

    private final SaldoConsolidadoService saldoConsolidadoService;

    /**
     * <p>DI Constructor.</p>
     */
    public SaldoConsolidadoController(SaldoConsolidadoService saldoConsolidadoService) {
        this.instanceId = getInstanceId(SaldoConsolidadoController.class);
        this.log = createLogger(SaldoConsolidadoController.class);
        this.saldoConsolidadoService = Objects.requireNonNull(saldoConsolidadoService, "saldoConsolidadoService cannot be null");
        log.info("#{}, lancamentoService={}", instanceId, saldoConsolidadoService.instanceId);
    }

    /**
     * GET /v1/saldos/consolidado — Consultar Saldo Diário Consolidado.
     * <p>
     * Retorna o relatório consolidado de saldo (entradas, saídas e saldo líquido) do comerciante referente a uma data civil.
     * </p>
     *
     * @param comercianteId Identificador do comerciante (obrigatório).
     * @param data          Data civil de referência (dd/MM/yyyy, obrigatória).
     * @param correlationId Identificador opcional de rastreamento distribuído.
     * @return ResponseEntity contendo o SaldoConsolidadoResponse.
     */
    @GetMapping("/consolidado")
    @Operation(
            summary = "Consultar saldo diário consolidado",
            description = "Retorna entradas, saídas e saldo líquido do comerciante em uma data civil."
    )
    public ResponseEntity<SaldoConsolidadoResponse> consultarSaldoConsolidado(
            @RequestParam @NotBlank(message = "O parâmetro comercianteId é obrigatório.") String comercianteId,
            @RequestParam String data,
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId
    ) {
        LocalDate dataConsolidacao = XDateBR.parse(data, "data");
        SaldoConsolidadoResponse response = saldoConsolidadoService.consultarSaldoConsolidado(comercianteId, dataConsolidacao);

        HttpHeaders headers = new HttpHeaders();
        if(correlationId != null && !correlationId.isBlank()) {
            headers.add("X-Correlation-Id", correlationId.trim());
        }
        headers.add("X-Cache-Status", "HIT");

        return ResponseEntity.ok().headers(headers).body(response);
    }
}
