package com.gec.carrefour.listeners;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import com.gec.carrefour.config.CosmosDbConfig;
import com.gec.carrefour.config.RuntimeConfig;
import com.gec.carrefour.config.ServiceBusConfig;
import com.gec.commons.domain.Lancamento;

import com.azure.cosmos.ChangeFeedProcessor;
import com.azure.cosmos.ChangeFeedProcessorBuilder;
import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.ChangeFeedProcessorOptions;
import com.azure.messaging.servicebus.ServiceBusMessage;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import jakarta.annotation.PreDestroy;

/**
 * <p>Leitor do Change Feed do container 'Lancamentos' do Azure Cosmos DB.
 * <p>Este componente registra em log cada documento novo ou alterado e o publica no tópico do Service Bus.
 * <p><p>Funcionamento:
 *     <ol>o processador guarda o progresso de leitura no container de leases ('Lancamentos-leases');</ol>
 *     <ol>várias instâncias da aplicação dividem as partições automaticamente pelos leases;</ol>
 *     <ol>o processador inicia no último evento do startup e para no shutdown.</ol>
 * <p><p>O container de leases precisa existir, com chave de partição {@code /id}.
 * <p><p>Para desligar a escuta: {@code cosmosdb.change-feed.enabled=false}.
 */
@Component
public class LancamentosChangeFeedListener {

    public final int instanceId;
    private final Logger log;
    private final RuntimeConfig runtimeConfig;
    private final CosmosDbConfig cosmosDbConfig;
    private final ObjectProvider<CosmosAsyncClient> clientProvider;
    private final ServiceBusConfig serviceBusConfig;
    private final ObjectProvider<ServiceBusSenderClient> senderProvider;
    private final ObjectMapper objectMapper;
    private final boolean enabled;

    private volatile ChangeFeedProcessor processor;

    /**
     * <p>DI Constructor.</p>
     * <p>O cliente é resolvido só no {@link #onReady()}, para manter a conexão fora do startup dos beans.</p>
     */
    public LancamentosChangeFeedListener(
            RuntimeConfig runtimeConfig,
            CosmosDbConfig cosmosDbConfig,
            ObjectProvider<CosmosAsyncClient> clientProvider,
            ServiceBusConfig serviceBusConfig,
            ObjectProvider<ServiceBusSenderClient> senderProvider,
            ObjectMapper objectMapper,
            @Value("${cosmosdb.change-feed.enabled:true}") boolean enabled
    ) {
        this.instanceId = getInstanceId(LancamentosChangeFeedListener.class);
        this.log = createLogger(LancamentosChangeFeedListener.class);
        this.runtimeConfig = Objects.requireNonNull(runtimeConfig, "runtimeConfig cannot be null");
        this.cosmosDbConfig = Objects.requireNonNull(cosmosDbConfig, "cosmosDbConfig cannot be null");
        this.clientProvider = Objects.requireNonNull(clientProvider, "clientProvider cannot be null");
        this.serviceBusConfig = Objects.requireNonNull(serviceBusConfig, "serviceBusConfig cannot be null");
        this.senderProvider = Objects.requireNonNull(senderProvider, "senderProvider cannot be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper cannot be null");
        this.enabled = enabled;
        log.info("#{}, runtimeConfig={}, cosmosDbConfig={}, serviceBusConfig={}",
                instanceId, runtimeConfig.instanceId, cosmosDbConfig.instanceId, serviceBusConfig.instanceId);
    }

    /**
     * Inicia a escuta do Change Feed. Uma falha aqui fica no log e não derruba a aplicação.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if(!enabled) {
            log.info("#{}, change feed desligado.", instanceId);
            return;
        }

        final var containerName = cosmosDbConfig.lancamentos.container;
        final var leasesName = cosmosDbConfig.lancamentos.leases;
        log.info("#{}, iniciando change feed: container '{}', leases '{}' ...", instanceId, containerName, leasesName);

        try {
            final var client = clientProvider.getObject();
            final var database = client.getDatabase(cosmosDbConfig.database);

            final var options = new ChangeFeedProcessorOptions()
                    /* Só documentos novos a partir de agora. Não reprocessa o histórico do container. */
                    .setStartFromBeginning(false)
                    /* Prefixo dos leases: permite mais de um processador no mesmo container de leases. */
                    .setLeasePrefix("lancamentos-" + containerName)
                    /* Intervalo entre leituras do feed quando não há mudanças. */
                    .setFeedPollDelay(Duration.ofSeconds(2));

            final ChangeFeedProcessor built = new ChangeFeedProcessorBuilder()
                    /*
                     * Nome do host do processador. Precisa ser único por instância: os leases guardam este nome.
                     * @see <a href="https://learn.microsoft.com/azure/cosmos-db/change-feed-processor">Change feed processor</a>
                     */
                    .hostName(runtimeConfig.hostNameUnique)
                    .feedContainer(database.getContainer(containerName))
                    .leaseContainer(database.getContainer(leasesName))
                    .handleChanges(this::onChanges)
                    .options(options)
                    .buildChangeFeedProcessor();

            built.start().block();
            this.processor = built;
            log.info("#{}, change feed iniciado.", instanceId);

        } catch (CosmosException e) {
            log.error("#{}, falha ao iniciar change feed: status={}, message={}",
                    instanceId, e.getStatusCode(), e.getMessage(), e);
        } catch (RuntimeException e) {
            log.error("#{}, falha ao iniciar change feed: {}", instanceId, e.getMessage(), e);
        }
    }

    /**
     * Recebe um lote de documentos do Change Feed. Aqui só registra em log.
     *
     * @param nodes documentos novos ou alterados.
     */
    void onChanges(List<JsonNode> nodes) {
        if(nodes == null || nodes.isEmpty()) return;

        log.info("#{}, change feed: {} lançamento(s) recebido(s).", instanceId, nodes.size());
        for(JsonNode node : nodes) {
            if(node == null) continue;

            try {
                final Lancamento item = objectMapper.treeToValue(node, Lancamento.class);
                log.info("#{}, change feed: id={}, comercianteId={}, tipo={}, valor={} {}, dataHora={}, descricao={}",
                        instanceId,
                        item.getId(),
                        item.getComercianteId(),
                        item.getTipoLancamento(),
                        item.getValor(),
                        item.getMoeda(),
                        item.getDataHoraLancamento(),
                        item.getDescricao());
                publish(node, item);
            } catch (RuntimeException | com.fasterxml.jackson.core.JsonProcessingException e) {
                log.warn("#{}, change feed: não foi possível ler o documento: {}", instanceId, node, e);
            }
        }
    }

    /**
     * Publica o documento alterado no tópico do Service Bus. O worker recebe este evento na
     * subscription dele. Uma falha aqui fica no log e não interrompe o change feed.
     *
     * @param node JSON original do documento.
     * @param item documento lido do change feed.
     */
    private void publish(JsonNode node, Lancamento item) {
        if(!serviceBusConfig.enabled || !serviceBusConfig.isConfigured()) return;

        try {
            final var sender = senderProvider.getObject();
            final var message = new ServiceBusMessage(objectMapper.writeValueAsString(node))
                    .setMessageId(item.getId())
                    .setSubject("lancamento-alterado");
            sender.sendMessage(message);
            log.info("#{}, change feed: evento publicado no tópico {}, id={}",
                    instanceId, serviceBusConfig.topic, item.getId());
        } catch (RuntimeException | com.fasterxml.jackson.core.JsonProcessingException e) {
            log.error("#{}, change feed: falha ao publicar o evento do id={}: {}",
                    instanceId, item.getId(), e.getMessage(), e);
        }
    }

    /**
     * Para o processador no shutdown da aplicação.
     */
    @PreDestroy
    public void onShutdown() {
        final var current = this.processor;
        if(current == null) return;
        log.info("#{}, parando change feed ...", instanceId);
        try {
            current.stop().block();
            log.info("#{}, change feed parado.", instanceId);
        } catch (RuntimeException e) {
            log.warn("#{}, falha ao parar change feed: {}", instanceId, e.getMessage());
        }
        this.processor = null;
    }
}
