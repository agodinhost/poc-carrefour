package com.gec.worker;

import com.gec.commons.domain.Lancamento;
import com.gec.commons.domain.SaldoConsolidado;

import com.microsoft.azure.functions.ExecutionContext;
import com.microsoft.azure.functions.annotation.FunctionName;
import com.microsoft.azure.functions.annotation.ServiceBusTopicTrigger;

import java.util.logging.Logger;

/**
 * <p>Azure Function that listens to the Service Bus topic used by the change-feed.
 * <p>Each message is a change-feed event with the Lancamento document as JSON. The function adds the
 * valor of the event to the daily consolidated balance of the merchant and writes the new totals to
 * the 'SaldosDiarios' container of the Cosmos DB:
 *     <ol>{@code CREDITO}: totalCreditos = totalCreditos + valor.</ol>
 *     <ol>{@code DEBITO}: totalDebitos = totalDebitos + valor.</ol>
 *     <ol>saldoFinal = totalCreditos - totalDebitos.</ol>
 * <p><p>The topic and the subscription come from the Function App settings:
 *     <ol>{@code SERVICEBUS_TOPIC} - topic name.</ol>
 *     <ol>{@code SERVICEBUS_WORKER_SUBSCRIPTION} - subscription name.</ol>
 *     <ol>{@code SERVICEBUS_CONNECTION} - connection string with listen rights.</ol>
 * <p>The Cosmos DB target comes from {@code COSMOSDB_*} (see {@link CosmosDbSettings}).
 */
public class LancamentoEventsFunction {

    /**
     * Name of the function, as shown in the Azure portal.
     */
    static final String FUNCTION_NAME = "lancamento-events";

    /**
     * Applies one change-feed event to the daily consolidated balance.
     * <p>A failure is rethrown on purpose: the Service Bus puts the message back in the queue, so a
     * transient Cosmos DB error does not lose the event. After the maximum delivery count the
     * message goes to the dead-letter queue.
     *
     * @param message body of the Service Bus message.
     * @param context execution context of the function host.
     */
    @FunctionName(FUNCTION_NAME)
    public void run(
            @ServiceBusTopicTrigger(
                    name = "message",
                    topicName = "%SERVICEBUS_TOPIC%",
                    subscriptionName = "%SERVICEBUS_WORKER_SUBSCRIPTION%",
                    connection = "SERVICEBUS_CONNECTION"
            )
            final String message,
            final ExecutionContext context
    ) {
        final Logger log = context.getLogger();
        final var invocationId = context.getInvocationId();

        log.info("#" + invocationId + ", change-feed event received, size=" + (message == null ? 0 : message.length()));

        if (message == null || message.isBlank()) {
            log.warning("#" + invocationId + ", empty message, nothing to do.");
            return;
        }

        try {
            final Lancamento item = SaldoConsolidadoService.parse(message);

            log.info("#" + invocationId + ", id=" + item.getId() +
                    ", comercianteId=" + item.getComercianteId() +
                    ", tipo=" + item.getTipoLancamento() +
                    ", valor=" + item.getValor() + " " + item.getMoeda() +
                    ", dataHora=" + item.getDataHoraLancamento() +
                    ", descricao=" + item.getDescricao());

            final SaldoConsolidado saldo = SaldoConsolidadoService.create(log).atualizar(item);

            log.info("#" + invocationId + ", saldo updated, id=" + saldo.getId() +
                    ", dataConsolidacao=" + saldo.getDataConsolidacao() +
                    ", totalCreditos=" + saldo.getTotalCreditos() +
                    ", totalDebitos=" + saldo.getTotalDebitos() +
                    ", saldoFinal=" + saldo.getSaldoFinal());
        } catch (Exception e) {
            /* Rethrow so the message is delivered again. */
            log.severe("#" + invocationId + ", failed to apply the saldo update: " + e.getMessage());
            throw new IllegalStateException("#" + invocationId + ", failed to apply the saldo update.", e);
        }
    }
}
