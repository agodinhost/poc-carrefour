package com.gec.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

import com.azure.cosmos.CosmosClient;
import com.azure.cosmos.CosmosClientBuilder;
import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.CosmosDatabase;

import java.lang.reflect.Constructor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

@DisplayName("worker CosmosDb tests")
// Tests use reflection to reach private members.
@SuppressWarnings("PMD.AvoidAccessibilityAlteration")
class CosmosDbTest {

    @Test
    void getSemConfiguracaoDeveFalhar() {
        assumeTrue(!CosmosDbSettings.fromEnvironment().isConfigured(),
                "environment has Cosmos DB settings");

        assertThatThrownBy(CosmosDb::get).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void instanciaDeveExporContainerECliente() throws Exception {
        CosmosDbSettings settings = new CosmosDbSettings(
                null, "https://localhost:8081", "c2VjcmV0", "API-Lancamentos", "SaldosDiarios");
        CosmosClient client = mock(CosmosClient.class);
        CosmosDatabase database = mock(CosmosDatabase.class);
        CosmosContainer container = mock(CosmosContainer.class);
        when(client.getDatabase("API-Lancamentos")).thenReturn(database);
        when(database.getContainer("SaldosDiarios")).thenReturn(container);

        Constructor<CosmosDb> constructor = CosmosDb.class.getDeclaredConstructor(CosmosDbSettings.class);
        constructor.setAccessible(true);

        try (MockedConstruction<CosmosClientBuilder> ignored = mockConstruction(
                CosmosClientBuilder.class, (builder, context) -> {
                    when(builder.endpoint(anyString())).thenReturn(builder);
                    when(builder.key(anyString())).thenReturn(builder);
                    when(builder.consistencyLevel(any())).thenReturn(builder);
                    when(builder.buildClient()).thenReturn(client);
                })) {
            CosmosDb instance = constructor.newInstance(settings);

            assertThat(instance.settings).isSameAs(settings);
            assertThat(instance.saldosContainer()).isSameAs(container);
            assertThat(instance.client()).isSameAs(client);
        }
    }
}
