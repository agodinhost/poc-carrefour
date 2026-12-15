package com.gec.carrefour.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.azure.messaging.servicebus.administration.ServiceBusAdministrationClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

@DisplayName("ServiceBusBootstrap tests")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class ServiceBusBootstrapTest {

    private ServiceBusConfig config(boolean enabled, String connection, String topic, boolean create) {
        return new ServiceBusConfig(connection, "", "", "RootManageSharedAccessKey",
                topic, "sub-1", enabled, create);
    }

    @Test
    @SuppressWarnings("unchecked")
    void desabilitadoNaoDeveCriarRecursos() {
        ObjectProvider<ServiceBusAdministrationClient> provider = mock(ObjectProvider.class);
        ServiceBusBootstrap bootstrap = new ServiceBusBootstrap(
                config(false, "conn", "topic", true), provider);

        bootstrap.onReady();

        verifyNoInteractions(provider);
    }

    @Test
    @SuppressWarnings("unchecked")
    void naoConfiguradoNaoDeveCriarRecursos() {
        ObjectProvider<ServiceBusAdministrationClient> provider = mock(ObjectProvider.class);
        ServiceBusBootstrap bootstrap = new ServiceBusBootstrap(
                config(true, "conn", "  ", true), provider);

        bootstrap.onReady();

        verifyNoInteractions(provider);
    }

    @Test
    @SuppressWarnings("unchecked")
    void createFalseNaoDeveCriarTopic() {
        ObjectProvider<ServiceBusAdministrationClient> provider = mock(ObjectProvider.class);
        ServiceBusBootstrap bootstrap = new ServiceBusBootstrap(
                config(true, "conn", "topic", false), provider);

        bootstrap.onReady();

        verifyNoInteractions(provider);
    }

    @Test
    @SuppressWarnings("unchecked")
    void createTrueDeveCriarTopicQuandoNaoExiste() {
        ObjectProvider<ServiceBusAdministrationClient> provider = mock(ObjectProvider.class);
        ServiceBusAdministrationClient admin = mock(ServiceBusAdministrationClient.class);
        when(provider.getObject()).thenReturn(admin);
        when(admin.getTopicExists("topic")).thenReturn(false);

        ServiceBusBootstrap bootstrap = new ServiceBusBootstrap(
                config(true, "conn", "topic", true), provider);
        bootstrap.onReady();

        verify(admin).createTopic("topic");
    }

    @Test
    @SuppressWarnings("unchecked")
    void createTrueNaoDeveCriarTopicExistente() {
        ObjectProvider<ServiceBusAdministrationClient> provider = mock(ObjectProvider.class);
        ServiceBusAdministrationClient admin = mock(ServiceBusAdministrationClient.class);
        when(provider.getObject()).thenReturn(admin);
        when(admin.getTopicExists("topic")).thenReturn(true);

        ServiceBusBootstrap bootstrap = new ServiceBusBootstrap(
                config(true, "conn", "topic", true), provider);
        bootstrap.onReady();

        verify(admin, never()).createTopic("topic");
    }

    @Test
    @SuppressWarnings("unchecked")
    void falhaAoCriarTopicDeveSerCapturada() {
        ObjectProvider<ServiceBusAdministrationClient> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenThrow(new RuntimeException("falha"));

        ServiceBusBootstrap bootstrap = new ServiceBusBootstrap(
                config(true, "conn", "topic", true), provider);

        bootstrap.onReady();
    }

    @Test
    void deveValidarConstrutores() {
        assertThatThrownBy(() -> new ServiceBusBootstrap(null, mock(ObjectProvider.class)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new ServiceBusBootstrap(config(true, "c", "t", false), null))
                .isInstanceOf(NullPointerException.class);
    }
}
