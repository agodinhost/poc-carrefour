package com.gec.carrefour.listeners;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Answers.RETURNS_SELF;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import com.gec.carrefour.config.CosmosDbConfig;
import com.gec.carrefour.config.ServiceBusConfig;
import com.gec.commons.XObjMapper;

import com.azure.cosmos.ChangeFeedProcessor;
import com.azure.cosmos.ChangeFeedProcessorBuilder;
import com.azure.cosmos.CosmosAsyncClient;
import com.azure.cosmos.CosmosAsyncContainer;
import com.azure.cosmos.CosmosAsyncDatabase;
import com.azure.cosmos.CosmosException;
import com.azure.messaging.servicebus.ServiceBusMessage;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;
import org.springframework.beans.factory.ObjectProvider;
import reactor.core.publisher.Mono;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

@DisplayName("LancamentosChangeFeedListener tests")
// Tests repeat fixture values and use reflection on private members.
@SuppressWarnings({"PMD.AvoidDuplicateLiterals", "PMD.AvoidAccessibilityAlteration"})
class LancamentosChangeFeedListenerTest {

    private static final ObjectMapper MAPPER = XObjMapper.createObjectMapper();

    private CosmosDbConfig cosmosConfig() {
        CosmosDbConfig.ContainerConfig lancamentos = new CosmosDbConfig.ContainerConfig(
                "Lancamentos", "/comercianteId", 365, "Lancamentos-leases", "host");
        return new CosmosDbConfig("API-Lancamentos", "c2VjcmV0", "https://localhost:8081",
                4000, false, new CosmosDbConfig.Containers(lancamentos));
    }

    private ServiceBusConfig serviceBusConfig(boolean enabled, String connection, String topic) {
        return new ServiceBusConfig(connection, "", "", "RootManageSharedAccessKey",
                topic, "sub-1", enabled, false);
    }

    private LancamentosChangeFeedListener listener(
            CosmosDbConfig cosmos,
            ObjectProvider<CosmosAsyncClient> clientProvider,
            ObjectProvider<ServiceBusSenderClient> senderProvider,
            ServiceBusConfig serviceBus,
            boolean enabled) {
        return new LancamentosChangeFeedListener(cosmos, clientProvider, senderProvider,
                serviceBus, MAPPER, enabled);
    }

    private JsonNode node(String json) throws Exception {
        return MAPPER.readTree(json);
    }

    private String validJson() {
        return "{\"id\":\"idem-1\",\"comercianteId\":\"merchant-1\",\"tipoLancamento\":\"CREDITO\"," +
                "\"valor\":100.50,\"moeda\":\"BRL\",\"descricao\":\"venda\"," +
                "\"dataHoraLancamento\":\"2026-12-13T10:15:30.000Z\"}";
    }

    @Test
    void deveValidarConstrutores() {
        ObjectProvider<CosmosAsyncClient> cp = mock(ObjectProvider.class);
        ObjectProvider<ServiceBusSenderClient> sp = mock(ObjectProvider.class);
        ServiceBusConfig sb = serviceBusConfig(false, "conn", "topic");

        assertThatThrownBy(() -> listener(null, cp, sp, sb, false))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> listener(cosmosConfig(), null, sp, sb, false))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> listener(cosmosConfig(), cp, null, sb, false))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> listener(cosmosConfig(), cp, sp, null, false))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new LancamentosChangeFeedListener(
                cosmosConfig(), cp, sp, sb, null, false))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void onReadyDesligadoNaoDeveCriarCliente() {
        ObjectProvider<CosmosAsyncClient> cp = mock(ObjectProvider.class);
        ObjectProvider<ServiceBusSenderClient> sp = mock(ObjectProvider.class);
        LancamentosChangeFeedListener listener = listener(cosmosConfig(), cp, sp,
                serviceBusConfig(false, "conn", "topic"), false);

        listener.onReady();

        verifyNoInteractions(cp);
    }

    @Test
    @SuppressWarnings("unchecked")
    void onReadyDeveCapturarCosmosException() {
        ObjectProvider<CosmosAsyncClient> cp = mock(ObjectProvider.class);
        CosmosException ex = mock(CosmosException.class);
        when(ex.getStatusCode()).thenReturn(503);
        when(cp.getObject()).thenThrow(ex);
        LancamentosChangeFeedListener listener = listener(cosmosConfig(), cp, mock(ObjectProvider.class),
                serviceBusConfig(false, "conn", "topic"), true);

        listener.onReady();

        verify(cp).getObject();
    }

    @Test
    @SuppressWarnings("unchecked")
    void onReadyDeveCapturarRuntimeException() {
        ObjectProvider<CosmosAsyncClient> cp = mock(ObjectProvider.class);
        when(cp.getObject()).thenThrow(new IllegalStateException("boom"));
        LancamentosChangeFeedListener listener = listener(cosmosConfig(), cp, mock(ObjectProvider.class),
                serviceBusConfig(false, "conn", "topic"), true);

        listener.onReady();
    }

    @Test
    @SuppressWarnings("unchecked")
    void onReadyDeveTentarIniciarProcessador() {
        ObjectProvider<CosmosAsyncClient> cp = mock(ObjectProvider.class);
        CosmosAsyncClient client = mock(CosmosAsyncClient.class);
        CosmosAsyncDatabase database = mock(CosmosAsyncDatabase.class);
        CosmosAsyncContainer container = mock(CosmosAsyncContainer.class);
        when(cp.getObject()).thenReturn(client);
        when(client.getDatabase("API-Lancamentos")).thenReturn(database);
        when(database.getContainer(anyString())).thenReturn(container);

        LancamentosChangeFeedListener listener = listener(cosmosConfig(), cp, mock(ObjectProvider.class),
                serviceBusConfig(false, "conn", "topic"), true);

        listener.onReady();
    }

    @Test
    @SuppressWarnings("unchecked")
    void construtorDeveAceitarHostnameNuloOuEmBranco() {
        CosmosDbConfig.ContainerConfig semHost = new CosmosDbConfig.ContainerConfig(
                "Lancamentos", "/comercianteId", 365, "Lancamentos-leases", null);
        CosmosDbConfig.ContainerConfig hostBranco = new CosmosDbConfig.ContainerConfig(
                "Lancamentos", "/comercianteId", 365, "Lancamentos-leases", "  ");

        LancamentosChangeFeedListener comNulo = listener(
                new CosmosDbConfig("API-Lancamentos", "c2VjcmV0", "https://localhost:8081",
                        4000, false, new CosmosDbConfig.Containers(semHost)),
                mock(ObjectProvider.class), mock(ObjectProvider.class),
                serviceBusConfig(false, "conn", "topic"), false);
        LancamentosChangeFeedListener comBranco = listener(
                new CosmosDbConfig("API-Lancamentos", "c2VjcmV0", "https://localhost:8081",
                        4000, false, new CosmosDbConfig.Containers(hostBranco)),
                mock(ObjectProvider.class), mock(ObjectProvider.class),
                serviceBusConfig(false, "conn", "topic"), false);

        assertThat(comNulo).isNotNull();
        assertThat(comBranco).isNotNull();
    }

    @Test
    @SuppressWarnings({"unchecked", "PMD.AvoidAccessibilityAlteration"})
    void onReadyDeveIniciarProcessadorEPararNoShutdown() throws Exception {
        ObjectProvider<CosmosAsyncClient> cp = mock(ObjectProvider.class);
        CosmosAsyncClient client = mock(CosmosAsyncClient.class);
        CosmosAsyncDatabase database = mock(CosmosAsyncDatabase.class);
        CosmosAsyncContainer container = mock(CosmosAsyncContainer.class);
        when(cp.getObject()).thenReturn(client);
        when(client.getDatabase("API-Lancamentos")).thenReturn(database);
        when(database.getContainer(anyString())).thenReturn(container);

        ChangeFeedProcessor processor = mock(ChangeFeedProcessor.class);
        when(processor.start()).thenReturn(Mono.empty());
        when(processor.stop()).thenReturn(Mono.empty());

        LancamentosChangeFeedListener listener = listener(cosmosConfig(), cp, mock(ObjectProvider.class),
                serviceBusConfig(false, "conn", "topic"), true);

        try (MockedConstruction<ChangeFeedProcessorBuilder> mocked = mockConstruction(
                ChangeFeedProcessorBuilder.class,
                withSettings().defaultAnswer(RETURNS_SELF),
                (builder, context) -> doReturn(processor).when(builder).buildChangeFeedProcessor())) {

            listener.onReady();

            verify(processor).start();
            Field field = LancamentosChangeFeedListener.class.getDeclaredField("processor");
            field.setAccessible(true);
            assertThat(field.get(listener)).isSameAs(processor);

            listener.onShutdown();
            verify(processor).stop();
            assertThat(field.get(listener)).isNull();
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void onChangesVazioOuNuloNaoDevePublicar() {
        ObjectProvider<ServiceBusSenderClient> sp = mock(ObjectProvider.class);
        LancamentosChangeFeedListener listener = listener(cosmosConfig(), mock(ObjectProvider.class), sp,
                serviceBusConfig(true, "conn", "topic"), true);

        listener.onChanges(null);
        listener.onChanges(List.of());

        verifyNoInteractions(sp);
    }

    @Test
    @SuppressWarnings("unchecked")
    void onChangesDevePublicarEventoValidoNoTopico() throws Exception {
        ObjectProvider<ServiceBusSenderClient> sp = mock(ObjectProvider.class);
        ServiceBusSenderClient sender = mock(ServiceBusSenderClient.class);
        when(sp.getObject()).thenReturn(sender);
        LancamentosChangeFeedListener listener = listener(cosmosConfig(), mock(ObjectProvider.class), sp,
                serviceBusConfig(true, "conn", "topic"), true);

        listener.onChanges(Arrays.asList(null, node(validJson())));

        ArgumentCaptor<ServiceBusMessage> captor = ArgumentCaptor.forClass(ServiceBusMessage.class);
        verify(sender).sendMessage(captor.capture());
        ServiceBusMessage message = captor.getValue();
        assertThat(message.getMessageId()).isEqualTo("idem-1");
        assertThat(message.getSubject()).isEqualTo("lancamento-alterado");
        assertThat(message.getBody().toString()).contains("idem-1");
    }

    @Test
    @SuppressWarnings("unchecked")
    void onChangesDeveDocumentoInvalidoSemPublicar() {
        ObjectProvider<ServiceBusSenderClient> sp = mock(ObjectProvider.class);
        LancamentosChangeFeedListener listener = listener(cosmosConfig(), mock(ObjectProvider.class), sp,
                serviceBusConfig(true, "conn", "topic"), true);

        JsonNode invalido = MAPPER.createObjectNode().put("tipoLancamento", "INVALIDO");
        listener.onChanges(List.of(invalido));

        verifyNoInteractions(sp);
    }

    @Test
    @SuppressWarnings("unchecked")
    void onChangesNaoDevePublicarQuandoServiceBusDesabilitadoOuNaoConfigurado() throws Exception {
        ObjectProvider<ServiceBusSenderClient> sp = mock(ObjectProvider.class);
        LancamentosChangeFeedListener disabled = listener(cosmosConfig(), mock(ObjectProvider.class), sp,
                serviceBusConfig(false, "conn", "topic"), true);
        disabled.onChanges(List.of(node(validJson())));

        LancamentosChangeFeedListener notConfigured = listener(cosmosConfig(), mock(ObjectProvider.class), sp,
                serviceBusConfig(true, "", "  "), true);
        notConfigured.onChanges(List.of(node(validJson())));

        verifyNoInteractions(sp);
    }

    @Test
    @SuppressWarnings("unchecked")
    void onChangesDeveCapturarFalhaAoPublicar() throws Exception {
        ObjectProvider<ServiceBusSenderClient> sp = mock(ObjectProvider.class);
        ServiceBusSenderClient sender = mock(ServiceBusSenderClient.class);
        when(sp.getObject()).thenReturn(sender);
        doThrow(new RuntimeException("falha")).when(sender).sendMessage(any(ServiceBusMessage.class));

        LancamentosChangeFeedListener listener = listener(cosmosConfig(), mock(ObjectProvider.class), sp,
                serviceBusConfig(true, "conn", "topic"), true);

        listener.onChanges(List.of(node(validJson())));

        verify(sender).sendMessage(any(ServiceBusMessage.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void onShutdownSemProcessadorNaoDeveFazerNada() {
        LancamentosChangeFeedListener listener = listener(cosmosConfig(), mock(ObjectProvider.class),
                mock(ObjectProvider.class), serviceBusConfig(false, "conn", "topic"), false);

        listener.onShutdown();
    }

    @Test
    @SuppressWarnings("unchecked")
    void onShutdownDevePararProcessadorECapturarFalha() throws Exception {
        LancamentosChangeFeedListener listener = listener(cosmosConfig(), mock(ObjectProvider.class),
                mock(ObjectProvider.class), serviceBusConfig(false, "conn", "topic"), false);
        Field field = LancamentosChangeFeedListener.class.getDeclaredField("processor");
        field.setAccessible(true);

        ChangeFeedProcessor processor = mock(ChangeFeedProcessor.class);
        when(processor.stop()).thenReturn(Mono.empty());
        field.set(listener, processor);

        listener.onShutdown();
        verify(processor).stop();
        assertThat(field.get(listener)).isNull();

        ChangeFeedProcessor failing = mock(ChangeFeedProcessor.class);
        when(failing.stop()).thenReturn(Mono.error(new RuntimeException("falha")));
        field.set(listener, failing);

        listener.onShutdown();
        verify(failing).stop();
        assertThat(field.get(listener)).isNull();
    }
}
