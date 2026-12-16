package com.gec.carrefour.config;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import com.gec.commons.exceptions.ConfigurationException;

import com.azure.core.credential.AzureNamedKeyCredential;
import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.azure.messaging.servicebus.administration.ServiceBusAdministrationClient;
import com.azure.messaging.servicebus.administration.ServiceBusAdministrationClientBuilder;
import org.slf4j.Logger;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.util.Objects;

/**
 * <p>Azure Service Bus Beans.
 * <p>Beans Spring podem construir clientes, mas não devem validar, provisionar ou depender da disponibilidade imediata de
 * recursos externos. Todo bootstrap de infraestrutura deve ocorrer fora do ciclo de criação dos beans.
 * <p><p>dev/hml/prd:
 *     <ol>infraestrutura cria namespace/topic/subscription.</ol>
 *     <ol>aplicação apenas usa.</ol>
 * <p><p>local:
 *     <ol>aplicação cria topic se necessário.</ol>
 */
@Configuration(proxyBeanMethods = false)
public class ServiceBusBeans {

    public final int instanceId;
    private final Logger log;
    private final ServiceBusConfig config;

    /**
     * <p>DI Constructor.</p>
     */
    public ServiceBusBeans(ServiceBusConfig serviceBusConfig) {
        this.instanceId = getInstanceId(ServiceBusBeans.class);
        this.log = createLogger(ServiceBusBeans.class);
        this.config = Objects.requireNonNull(serviceBusConfig, "serviceBusConfig cannot be null");
        log.info("#{}, serviceBusConfig={}", instanceId, serviceBusConfig.instanceId);
    }

    /**
     * Sender of the configured topic, used to publish messages. Creating a sender does not connect.
     *
     * <p>In SDK 7.19 the client has no shared reference: the builder creates the sender directly.</p>
     */
    @Bean("serviceBusSender")
    @Lazy
    public ServiceBusSenderClient serviceBusSender() {
        final var name = config.topic;
        final ServiceBusSenderClient senderClient;
        if (!config.connectionString.isBlank()) {
            log.debug("#{}, ***** getting service bus sender for topic {}, using connectionString ...", instanceId, name);
            senderClient = new ServiceBusClientBuilder()
                    .connectionString(config.connectionString)
                    .sender()
                    .topicName(name)
                    .buildClient();

        } else if (!config.endpoint.isBlank()) {
            log.debug("#{}, ***** getting service bus sender for topic {}, using endpoint ...", instanceId, name);
            senderClient = new ServiceBusClientBuilder()
                    .credential(
                            config.endpoint,
                            new AzureNamedKeyCredential(config.keyName, config.key)
                    )
                    .sender()
                    .topicName(name)
                    .buildClient();

        } else {
            throw new ConfigurationException("Erro na configuração do Azure Service Bus: connection-string OU endpoint/key obrigatórios.");
        }
        log.debug("#{}, service bus sender for topic {} resolved.", instanceId, name);
        return senderClient;
    }

    /**
     * Administration client, used to create the topic in the local profile.
     */
    @Bean("serviceBusAdministrationClient")
    @Lazy
    public ServiceBusAdministrationClient serviceBusAdministrationClient() {
        final ServiceBusAdministrationClient adminClient;
        if (!config.connectionString.isBlank()) {
            log.debug("#{}, ***** getting service bus administration client reference, using connectionString ...", instanceId);
            adminClient = new ServiceBusAdministrationClientBuilder()
                    .connectionString(config.connectionString)
                    .buildClient();

        } else if (!config.endpoint.isBlank()) {
            log.debug("#{}, ***** getting service bus administration client reference, using endpoint ...", instanceId);
            adminClient = new ServiceBusAdministrationClientBuilder()
                    .credential(
                            config.endpoint,
                            new DefaultAzureCredentialBuilder().build()
                    )
                    .buildClient();
        } else {
            throw new ConfigurationException("Erro na configuração do Azure Service Bus: connection-string OU endpoint/key obrigatórios.");
        }
        log.debug("#{}, service bus administration client reference resolved.", instanceId);
        return adminClient;
    }
}
