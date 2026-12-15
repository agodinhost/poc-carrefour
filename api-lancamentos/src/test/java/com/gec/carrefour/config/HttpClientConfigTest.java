package com.gec.carrefour.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.web.client.RestTemplate;

@DisplayName("HttpClientConfig tests")
class HttpClientConfigTest {

    @AfterEach
    void limparMdc() {
        MDC.clear();
    }

    @Test
    void deveAdicionarCorrelationIdQuandoPresente() throws Exception {
        HttpClientConfig config = new HttpClientConfig();
        RestTemplate restTemplate = config.restTemplate(new RestTemplateBuilder());
        assertThat(restTemplate).isNotNull();
        assertThat(restTemplate.getInterceptors()).hasSize(1);

        MDC.put(CorrelationIdFilter.MDC_KEY, "trace-1");
        MockClientHttpRequest request = new MockClientHttpRequest();
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        ClientHttpResponse response = mock(ClientHttpResponse.class);
        when(execution.execute(any(), any())).thenReturn(response);

        ClientHttpResponse result = restTemplate.getInterceptors().get(0)
                .intercept(request, new byte[0], execution);

        assertThat(result).isSameAs(response);
        assertThat(request.getHeaders().getFirst(CorrelationIdFilter.HEADER)).isEqualTo("trace-1");
        verify(execution).execute(any(), any());
    }

    @Test
    void naoDeveAdicionarHeaderQuandoMdcAusente() throws Exception {
        HttpClientConfig config = new HttpClientConfig();
        RestTemplate restTemplate = config.restTemplate(new RestTemplateBuilder());

        MockClientHttpRequest request = new MockClientHttpRequest();
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        when(execution.execute(any(), any())).thenReturn(mock(ClientHttpResponse.class));

        restTemplate.getInterceptors().get(0).intercept(request, new byte[0], execution);

        assertThat(request.getHeaders().containsKey(CorrelationIdFilter.HEADER)).isFalse();
    }
}
