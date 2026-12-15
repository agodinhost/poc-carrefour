package com.gec.carrefour.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.CosmosDatabase;
import com.azure.cosmos.models.CosmosContainerProperties;
import com.azure.cosmos.models.ThroughputProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

@DisplayName("CosmosDbConfig and related beans tests")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class CosmosDbConfigTest {

    private CosmosDbConfig config(boolean create) {
        CosmosDbConfig.ContainerConfig lancamentos =
                new CosmosDbConfig.ContainerConfig("Lancamentos", "/comercianteId", 365, "leases", "host");
        CosmosDbConfig.ContainerConfig saldos =
                new CosmosDbConfig.ContainerConfig("SaldosDiarios", "/comercianteId", 730, null, null);
        return new CosmosDbConfig("API-Lancamentos", "c2VjcmV0", "https://localhost:8081",
                4000, create, new CosmosDbConfig.Containers(lancamentos, saldos));
    }

    @Test
    void deveExporCamposDaConfiguracao() {
        CosmosDbConfig config = config(false);

        assertThat(config.database).isEqualTo("API-Lancamentos");
        assertThat(config.endpoint).isEqualTo("https://localhost:8081");
        assertThat(config.autoscaleMaxThroughput).isEqualTo(4000);
        assertThat(config.createIfNotExists).isFalse();
        assertThat(config.lancamentos.container).isEqualTo("Lancamentos");
        assertThat(config.lancamentos.leases).isEqualTo("leases");
        assertThat(config.saldosDiarios.ttl).isEqualTo(730);
        assertThat(config.instanceId).isPositive();
    }

    @Test
    void deveRejeitarConfigNula() {
        assertThatThrownBy(() -> new CosmosDbBeans(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new CosmosDbBootstrap(null, mock(ObjectProvider.class)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new CosmosDbBootstrap(config(false), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void cosmosDbBeansDeveResolverDatabaseEContainers() {
        CosmosDbConfig config = config(false);
        CosmosDbBeans beans = new CosmosDbBeans(config);

        assertThat(beans.getDatabaseName()).isEqualTo("API-Lancamentos");
        assertThat(beans.getMappingBasePackages()).containsExactly("com.gec.carrefour.repository");
        assertThat(beans.cosmosClientBuilder()).isInstanceOf(CosmosClientBuilder.class);

        CosmosClient client = mock(CosmosClient.class);
        CosmosDatabase database = mock(CosmosDatabase.class);
        CosmosContainer container = mock(CosmosContainer.class);
        when(client.getDatabase("API-Lancamentos")).thenReturn(database);
        when(database.getContainer(anyString())).thenReturn(container);

        assertThat(beans.cosmosDatabase(client)).isSameAs(database);
        assertThat(beans.lancamentos(database)).isSameAs(container);
        assertThat(beans.saldosDiarios(database)).isSameAs(container);
        verify(database).getContainer("Lancamentos");
        verify(database).getContainer("SaldosDiarios");
    }

    @Test
    @SuppressWarnings("unchecked")
    void bootstrapLocalDeveCriarDatabaseEContainers() {
        CosmosDbConfig config = config(true);
        ObjectProvider<CosmosClient> provider = mock(ObjectProvider.class);
        CosmosClient client = mock(CosmosClient.class);
        CosmosDatabase database = mock(CosmosDatabase.class);
        when(provider.getObject()).thenReturn(client);
        when(client.createDatabaseIfNotExists(eq("API-Lancamentos"), any(ThroughputProperties.class)))
                .thenReturn(null);
        when(client.getDatabase("API-Lancamentos")).thenReturn(database);
        when(database.createContainerIfNotExists(any(CosmosContainerProperties.class))).thenReturn(null);

        CosmosDbBootstrap bootstrap = new CosmosDbBootstrap(config, provider);
        bootstrap.onReady();

        verify(client).createDatabaseIfNotExists(eq("API-Lancamentos"), any(ThroughputProperties.class));
        verify(database, org.mockito.Mockito.times(2)).createContainerIfNotExists(any(CosmosContainerProperties.class));
        bootstrap.onShutdown();
    }

    @Test
    @SuppressWarnings("unchecked")
    void bootstrapLocalNaoDeveCriarQuandoDesabilitado() {
        ObjectProvider<CosmosClient> provider = mock(ObjectProvider.class);
        CosmosDbBootstrap bootstrap = new CosmosDbBootstrap(config(false), provider);

        bootstrap.onReady();
        bootstrap.onShutdown();

        verifyNoInteractions(provider);
    }
}
