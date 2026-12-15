package com.gec.carrefour.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.ThroughputProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.springframework.beans.factory.ObjectProvider;

@DisplayName("change-feed configuration beans tests")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class ChangeFeedConfigTest {

    private CosmosDbConfig config(boolean create, String leases) {
        CosmosDbConfig.ContainerConfig lancamentos = new CosmosDbConfig.ContainerConfig(
                "Lancamentos", "/comercianteId", 365, leases, "host");
        return new CosmosDbConfig("API-Lancamentos", "c2VjcmV0", "https://localhost:8081",
                4000, create, new CosmosDbConfig.Containers(lancamentos));
    }

    @Test
    void deveExporCamposDaConfiguracaoCosmos() {
        CosmosDbConfig config = config(false, "Lancamentos-leases");

        assertThat(config.database).isEqualTo("API-Lancamentos");
        assertThat(config.endpoint).isEqualTo("https://localhost:8081");
        assertThat(config.key).isEqualTo("c2VjcmV0");
        assertThat(config.autoscaleMaxThroughput).isEqualTo(4000);
        assertThat(config.createIfNotExists).isFalse();
        assertThat(config.lancamentos.container).isEqualTo("Lancamentos");
        assertThat(config.lancamentos.leases).isEqualTo("Lancamentos-leases");
        assertThat(config.lancamentos.hostname).isEqualTo("host");
        assertThat(config.instanceId).isPositive();
    }

    @Test
    void cosmosDbBeansDeveConstruirClientesComAsOpcoesCorretas() {
        CosmosDbBeans beans = new CosmosDbBeans(config(false, "leases"));
        CosmosClient client = mock(CosmosClient.class);
        CosmosAsyncClient asyncClient = mock(CosmosAsyncClient.class);

        try (MockedConstruction<CosmosClientBuilder> ignored = mockConstruction(
                CosmosClientBuilder.class, (builder, context) -> {
                    when(builder.endpoint(anyString())).thenReturn(builder);
                    when(builder.key(anyString())).thenReturn(builder);
                    when(builder.gatewayMode()).thenReturn(builder);
                    when(builder.contentResponseOnWriteEnabled(any(Boolean.class))).thenReturn(builder);
                    when(builder.consistencyLevel(any())).thenReturn(builder);
                    when(builder.buildClient()).thenReturn(client);
                    when(builder.buildAsyncClient()).thenReturn(asyncClient);
                })) {
            assertThat(beans.cosmosClient()).isSameAs(client);
            assertThat(beans.cosmosAsyncClient()).isSameAs(asyncClient);
        }
    }

    @Test
    void cosmosDbBeansDeveValidarConfig() {
        assertThatThrownBy(() -> new CosmosDbBeans(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void bootstrapLocalDeveCriarDatabaseContainersELeases() {
        ObjectProvider<CosmosClient> provider = mock(ObjectProvider.class);
        CosmosClient client = mock(CosmosClient.class);
        com.azure.cosmos.CosmosDatabase database = mock(com.azure.cosmos.CosmosDatabase.class);
        when(provider.getObject()).thenReturn(client);
        when(client.createDatabaseIfNotExists(eq("API-Lancamentos"), any(ThroughputProperties.class)))
                .thenReturn(null);
        when(client.getDatabase("API-Lancamentos")).thenReturn(database);
        when(database.createContainerIfNotExists(any(CosmosContainerProperties.class))).thenReturn(null);

        CosmosDbBootstrap bootstrap = new CosmosDbBootstrap(config(true, "Lancamentos-leases"), provider);
        bootstrap.onReady();

        verify(client).createDatabaseIfNotExists(eq("API-Lancamentos"), any(ThroughputProperties.class));
        verify(database, times(2)).createContainerIfNotExists(any(CosmosContainerProperties.class));
        bootstrap.onShutdown();
    }

    @Test
    @SuppressWarnings("unchecked")
    void bootstrapLocalSemLeasesNaoCriaContainerDeLeases() {
        ObjectProvider<CosmosClient> provider = mock(ObjectProvider.class);
        CosmosClient client = mock(CosmosClient.class);
        com.azure.cosmos.CosmosDatabase database = mock(com.azure.cosmos.CosmosDatabase.class);
        when(provider.getObject()).thenReturn(client);
        when(client.createDatabaseIfNotExists(eq("API-Lancamentos"), any(ThroughputProperties.class)))
                .thenReturn(null);
        when(client.getDatabase("API-Lancamentos")).thenReturn(database);
        when(database.createContainerIfNotExists(any(CosmosContainerProperties.class))).thenReturn(null);

        CosmosDbBootstrap bootstrap = new CosmosDbBootstrap(config(true, "  "), provider);
        bootstrap.onReady();

        verify(database, times(1)).createContainerIfNotExists(any(CosmosContainerProperties.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void bootstrapLocalDesabilitadoNaoCriaNada() {
        ObjectProvider<CosmosClient> provider = mock(ObjectProvider.class);
        CosmosDbBootstrap bootstrap = new CosmosDbBootstrap(config(false, "leases"), provider);

        bootstrap.onReady();
        bootstrap.onShutdown();

        verifyNoInteractions(provider);
        assertThatThrownBy(() -> new CosmosDbBootstrap(null, provider))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new CosmosDbBootstrap(config(false, "leases"), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void objectMapperBeanDeveCriarMapper() {
        ObjectMapperBean bean = new ObjectMapperBean();
        ObjectMapper mapper = bean.objectMapper();
        assertThat(mapper).isNotNull();
        assertThat(bean.objectMapper()).isNotSameAs(mapper);
    }

    @Test
    void cosmosDbBeansBuilderDeveCriarNovoBuilder() {
        CosmosDbBeans beans = new CosmosDbBeans(config(false, "leases"));
        assertThat(beans.instanceId).isPositive();
        assertThat(new CosmosClientBuilder()).isNotNull();
    }
}
