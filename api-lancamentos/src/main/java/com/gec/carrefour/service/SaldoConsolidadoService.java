package com.gec.carrefour.service;

import com.gec.carrefour.domain.Moeda;
import com.gec.carrefour.domain.SaldoConsolidado;
import com.gec.carrefour.domain.TipoLancamento;
import com.gec.carrefour.dtos.SaldoConsolidadoResponse;
import com.gec.carrefour.repository.SaldoConsolidadoDocument;
import com.gec.carrefour.repository.SaldoConsolidadoRepository;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

/**
 * Serviço de aplicação para gestão do Saldo Consolidado Diário (Read Side / Financial Accounting).
 * <p>
 * Otimizado para permitir consultas ultra-rápidas via Point Read no Azure Cosmos DB (1 RU / &lt; 10ms)
 * e processamento assíncrono de eventos de atualização de saldo.
 * </p>
 */
@Service("saldoConsolidadoService")
public class SaldoConsolidadoService {

    public final int instanceId;
    private final Logger log;
    private final SaldoConsolidadoRepository saldoRepository;

    /**
     * <p>DI Constructor.</p>
     */
    public SaldoConsolidadoService(SaldoConsolidadoRepository saldoRepository) {
        this.instanceId = getInstanceId(SaldoConsolidadoService.class);
        this.log = createLogger(SaldoConsolidadoService.class);
        this.saldoRepository = Objects.requireNonNull(saldoRepository, "saldoRepository cannot be null");
        log.info("#{}", instanceId);
    }

    /**
     * Consulta o saldo consolidado diário de um comerciante para uma data civil de referência.
     * <p>
     * Realiza Point Read com a chave determinística '{comercianteId}_{dataConsolidacao}',
     * suportando picos de 50 req/s com latência &lt; 10ms e consumo de apenas 1 RU.
     * </p>
     *
     * @param comercianteId ID do comerciante (Partition Key).
     * @param data          Data civil de referência da apuração.
     * @return DTO {@link SaldoConsolidadoResponse} com os valores acumulados.
     */
    public SaldoConsolidadoResponse consultarSaldoConsolidado(
            String comercianteId,
            LocalDate data
    ) {
        log.info("Consultando saldo consolidado diário via Point Read. ComercianteId: {}, Data: {}", comercianteId, data);

        String id = SaldoConsolidadoDocument.gerarIdDocumento(comercianteId, data);

        Optional<SaldoConsolidadoDocument> saldoOpt = saldoRepository.findByIdAndComercianteId(id, comercianteId);

        if (saldoOpt.isEmpty()) {
            log.info("Nenhum saldo encontrado para comercianteId: {} na data: {}. Retornando saldo zerado.", comercianteId, data);
            return new SaldoConsolidadoResponse(
                    comercianteId,
                    data,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    Moeda.BRL,
                    Instant.now()
            );
        }

        return mapToResponse(saldoOpt.get());
    }

    /**
     * Processa assincronamente a acumulação de um lançamento no saldo consolidado diário.
     * <p>
     * Método invocado pelo worker consumidor do Azure Service Bus / Change Feed CDC.
     * </p>
     *
     * @param comercianteId    ID do comerciante.
     * @param dataConsolidacao Data civil da apuração.
     * @param tipoLancamento   Tipo da operação (CREDITO ou DEBITO).
     * @param valor            Valor monetário da operação.
     * @param moeda            Moeda da operação (padrão BRL).
     * @return {@link SaldoConsolidadoResponse} com a projeção atualizada.
     */
    public SaldoConsolidadoResponse atualizarSaldoAssincrono(
            String comercianteId,
            LocalDate dataConsolidacao,
            TipoLancamento tipoLancamento,
            BigDecimal valor,
            Moeda moeda
    ) {
        log.info("Atualizando saldo consolidado assíncrono. ComercianteId: {}, Data: {}, Tipo: {}, Valor: {}",
                comercianteId, dataConsolidacao, tipoLancamento, valor);

        String id = SaldoConsolidadoDocument.gerarIdDocumento(comercianteId, dataConsolidacao);

        // Busca o documento NoSQL existente ou inicializa um novo
        SaldoConsolidadoDocument doc = saldoRepository.findByIdAndComercianteId(id, comercianteId)
                .orElseGet(() -> new SaldoConsolidadoDocument(
                        id,
                        comercianteId,
                        dataConsolidacao,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        moeda != null ? moeda : Moeda.BRL,
                        Instant.now()
                ));

        // Re-idrata a entidade de domínio para aplicar a regra de cálculo acumulativo com segurança
        SaldoConsolidado saldoDominio = new SaldoConsolidado(
                doc.getId(),
                doc.getComercianteId(),
                doc.getDataConsolidacao(),
                doc.getTotalCreditos(),
                doc.getTotalDebitos(),
                doc.getSaldoFinal(),
                doc.getMoeda(),
                doc.getUltimaAtualizacao()
        );

        // Aplica a regra de negócio do domínio
        saldoDominio.acumularOperacao(tipoLancamento, valor);

        // Converte de volta para documento de infraestrutura e salva
        SaldoConsolidadoDocument atualizado = new SaldoConsolidadoDocument(
                saldoDominio.getId(),
                saldoDominio.getComercianteId(),
                saldoDominio.getDataConsolidacao(),
                saldoDominio.getTotalCreditos(),
                saldoDominio.getTotalDebitos(),
                saldoDominio.getSaldoFinal(),
                saldoDominio.getMoeda(),
                saldoDominio.getUltimaAtualizacao()
        );

        SaldoConsolidadoDocument salvo = saldoRepository.save(atualizado);
        log.info("Saldo consolidado atualizado com sucesso no Cosmos DB. ComercianteId: {}, SaldoFinal: {}",
                comercianteId, salvo.getSaldoFinal());

        return mapToResponse(salvo);
    }

    private SaldoConsolidadoResponse mapToResponse(SaldoConsolidadoDocument doc) {
        return new SaldoConsolidadoResponse(
                doc.getComercianteId(),
                doc.getDataConsolidacao(),
                doc.getTotalCreditos(),
                doc.getTotalDebitos(),
                doc.getSaldoFinal(),
                doc.getMoeda(),
                doc.getUltimaAtualizacao()
        );
    }
}
