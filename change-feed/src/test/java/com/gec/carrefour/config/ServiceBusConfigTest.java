package com.gec.carrefour.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.azure.messaging.servicebus.administration.ServiceBusAdministrationClient;

import com.gec.commons.exceptions.ConfigurationException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ServiceBus configuration tests")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class ServiceBusConfigTest {

    private static final String CONNECTION =
            "Endpoint=sb://test.servicebus.windows.net/;SharedAccessKeyName=RootManageSharedAccessKey;SharedAccessKey=c2VjcmV0";

    private ServiceBusConfig config(String connection, String endpoint, String key, String keyName,
                                    String topic, String subscription, boolean enabled, boolean create) {
        return new ServiceBusConfig(connection, endpoint, key, keyName, topic, subscription, enabled, create);
    }

    @Test
    void deveExporCamposDaConfiguracao() {
        ServiceBusConfig config = config(CONNECTION, "https://test.servicebus.windows.net/", "c2VjcmV0",
                "RootManageSharedAccessKey", "topic-1", "sub-1", true, false);

        assertThat(config.connectionString).isEqualTo(CONNECTION);
        assertThat(config.endpoint).isEqualTo("https://test.servicebus.windows.net/");
        assertThat(config.key).isEqualTo("c2VjcmV0");
        assertThat(config.keyName).isEqualTo("RootManageSharedAccessKey");
        assertThat(config.topic).isEqualTo("topic-1");
        assertThat(config.subscription).isEqualTo("sub-1");
        assertThat(config.enabled).isTrue();
        assertThat(config.create).isFalse();
        assertThat(config.instanceId).isPositive();
    }

    @Test
    void isConfiguredDeveAceitarConnectionStringOuEndpointComTopico() {
        assertThat(config(CONNECTION, "", "", "k", "topic", "", true, false).isConfigured()).isTrue();
        assertThat(config("", "https://ep/", "", "k", "topic", "", true, false).isConfigured()).isTrue();
        assertThat(config(CONNECTION, "", "", "k", "  ", "", true, false).isConfigured()).isFalse();
        assertThat(config("   ", "", "", "k", "topic", "", true, false).isConfigured()).isFalse();
        assertThat(config(CONNECTION, "", "", "k", "topic", "", true, true).isConfigured()).isTrue();
    }

    @Test
    void serviceBusBeansDeveCriarSenderComConnectionString() {
        ServiceBusBeans beans = new ServiceBusBeans(
                config(CONNECTION, "", "", "k", "topic-1", "sub-1", true, false));
        ServiceBusSenderClient sender = beans.serviceBusSender();
        assertThat(sender).isNotNull();
        sender.close();
    }

    @Test
    void serviceBusBeansDeveCriarSenderComEndpoint() {
        ServiceBusBeans beans = new ServiceBusBeans(
                config("", "https://test.servicebus.windows.net/", "c2VjcmV0", "RootManageSharedAccessKey",
                        "topic-1", "sub-1", true, false));
        ServiceBusSenderClient sender = beans.serviceBusSender();
        assertThat(sender).isNotNull();
        sender.close();
    }

    @Test
    void serviceBusBeansDeveFalharSemConfiguracao() {
        ServiceBusBeans beans = new ServiceBusBeans(
                config("", "", "", "k", "topic-1", "sub-1", true, false));

        assertThatThrownBy(beans::serviceBusSender).isInstanceOf(ConfigurationException.class);
        assertThatThrownBy(beans::serviceBusAdministrationClient).isInstanceOf(ConfigurationException.class);
        assertThatThrownBy(() -> new ServiceBusBeans(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void serviceBusBeansDeveCriarAdminComConnectionString() {
        ServiceBusBeans beans = new ServiceBusBeans(
                config(CONNECTION, "", "", "k", "topic-1", "sub-1", true, false));
        ServiceBusAdministrationClient admin = beans.serviceBusAdministrationClient();
        assertThat(admin).isNotNull();
    }

    @Test
    void serviceBusBeansDeveCriarAdminComEndpoint() {
        ServiceBusBeans beans = new ServiceBusBeans(
                config("", "https://test.servicebus.windows.net/", "c2VjcmV0", "RootManageSharedAccessKey",
                        "topic-1", "sub-1", true, false));
        ServiceBusAdministrationClient admin = beans.serviceBusAdministrationClient();
        assertThat(admin).isNotNull();
    }
}
