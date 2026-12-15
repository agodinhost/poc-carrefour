package com.gec.worker;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("CosmosDbSettings tests")
class CosmosDbSettingsTest {

    @Test
    void deveUsarDefaultsEIndicarNaoConfigurado() {
        CosmosDbSettings settings = new CosmosDbSettings(null, "  ", "", " ", null);

        assertThat(settings.connectionString).isNull();
        assertThat(settings.endpoint).isNull();
        assertThat(settings.key).isNull();
        assertThat(settings.database).isEqualTo(CosmosDbSettings.DEFAULT_DATABASE);
        assertThat(settings.saldoContainer).isEqualTo(CosmosDbSettings.DEFAULT_SALDO_CONTAINER);
        assertThat(settings.isConfigured()).isFalse();
        assertThat(settings.accountEndpoint()).isNull();
        assertThat(settings.accountKey()).isNull();
        assertThat(settings.toString())
                .contains("API-Lancamentos")
                .contains("SaldosDiarios");
    }

    @Test
    void deveLerEndpointEChaveDoConnectionString() {
        CosmosDbSettings settings = new CosmosDbSettings(
                " AccountEndpoint=https://acc.documents.azure.com:443/ ; AccountKey=abc== ; ; Ignored ",
                null, null, " banco ", " saldos ");

        assertThat(settings.database).isEqualTo("banco");
        assertThat(settings.saldoContainer).isEqualTo("saldos");
        assertThat(settings.isConfigured()).isTrue();
        assertThat(settings.accountEndpoint()).isEqualTo("https://acc.documents.azure.com:443/");
        assertThat(settings.accountKey()).isEqualTo("abc==");
    }

    @Test
    void endpointEChaveExplicitosDevemTerPrioridade() {
        CosmosDbSettings settings = new CosmosDbSettings(
                "AccountEndpoint=https://cs/;AccountKey=cs-key",
                "https://explicit/", "explicit-key", null, null);

        assertThat(settings.accountEndpoint()).isEqualTo("https://explicit/");
        assertThat(settings.accountKey()).isEqualTo("explicit-key");
    }

    @Test
    void valoresVaziosNoConnectionStringDevemVirarNulos() {
        CosmosDbSettings settings = new CosmosDbSettings(
                "AccountEndpoint=;AccountKey=   ;Invalid;=x", null, null, null, null);

        assertThat(settings.accountEndpoint()).isNull();
        assertThat(settings.accountKey()).isNull();
        assertThat(settings.isConfigured()).isFalse();
    }

    @Test
    void deveLerConfiguracaoDoAmbiente() {
        assertThat(CosmosDbSettings.fromEnvironment()).isNotNull();
    }

    @Test
    void connectionStringSemEndpointOuChaveNaoDeveConfigurar() {
        CosmosDbSettings settings = new CosmosDbSettings("AccountEndpoint=https://acc/", null, null, null, null);

        assertThat(settings.isConfigured()).isFalse();
        assertThat(settings.accountKey()).isNull();
    }
}
