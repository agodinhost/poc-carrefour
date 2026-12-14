package com.gec.worker;

import com.fasterxml.jackson.databind.JsonNode;
import com.gec.commons.XJson;
import com.gec.commons.domain.Lancamento;
import com.microsoft.azure.functions.ExecutionContext;
import com.microsoft.azure.functions.annotation.FunctionName;
import com.microsoft.azure.functions.annotation.ServiceBusTopicTrigger;

import java.util.logging.Logger;

/**
 * <p>Azure Function that listens to the Service Bus topic used by the change-feed.
 * <p>Each message is a change-feed event with the Lancamento document as JSON. The function
 * reads the JSON with the shared library ({@link XJson}, {@link Lancamento}) and logs its content.
 * <p><p>The topic and the subscription come from the Function App settings:
 *     <ol>{@code SERVICEBUS_TOPIC} - topic name, default 'lancamentos'.</ol>
 *     <ol>{@code SERVICEBUS_WORKER_SUBSCRIPTION} - subscription name, default 'worker-sub'.</ol>
 *     <ol>{@code SERVICEBUS_CONNECTION} - connection string with listen rights.</ol>
 */
public class LancamentoEventsFunction {

    /**
     * Name of the function, as shown in the Azure portal.
     */
    static final String FUNCTION_NAME = "lancamento-events";

    /**
     * Receives one message of the topic and logs it.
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
            log.warning("#" + invocationId + ", empty message, nothing to log.");
            return;
        }

        try {
            final JsonNode node = XJson.getObjectMapper().readTree(message);
            final Lancamento item = XJson.getObjectMapper().treeToValue(node, Lancamento.class);

            log.info("#" + invocationId + ", id=" + item.getId()
                    + ", comercianteId=" + item.getComercianteId()
                    + ", tipo=" + item.getTipoLancamento()
                    + ", valor=" + item.getValor() + " " + item.getMoeda()
                    + ", dataHora=" + item.getDataHoraLancamento()
                    + ", descricao=" + item.getDescricao());

        } catch (Exception e) {
            /* Keep the raw content: the event is logged even when it does not match the known model. */
            log.warning("#" + invocationId + ", could not read the event: " + e.getMessage());
            log.info("#" + invocationId + ", raw body=" + message);
        }
    }
}
