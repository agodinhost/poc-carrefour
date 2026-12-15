package com.gec.carrefour.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.azure.spring.cloud.feature.management.FeatureManager;
import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import reactor.core.publisher.Mono;

@DisplayName("Simple configuration beans tests")
class SimpleConfigBeansTest {

    @Test
    void deveCriarObjectMapperBean() {
        ObjectMapperBean bean = new ObjectMapperBean();
        assertThat(bean.objectMapper()).isNotNull();
        assertThat(bean.objectMapper()).isNotSameAs(bean.objectMapper());
    }

    @Test
    void deveCriarOpenApi() {
        OpenApiConfig config = new OpenApiConfig();
        OpenAPI openAPI = config.apiLancamentosOpenAPI("app-teste", "1.2.3");

        assertThat(openAPI.getInfo().getTitle()).contains("app-teste");
        assertThat(openAPI.getInfo().getVersion()).isEqualTo("1.2.3");
        assertThat(openAPI.getInfo().getContact().getName()).isEqualTo("GEC");
        assertThat(openAPI.getInfo().getLicense().getName()).isEqualTo("Proprietary");
    }

    @Test
    void deveConsultarFeatureFlags() {
        FeatureManager manager = mock(FeatureManager.class);
        FeatureFlags flags = new FeatureFlags(manager);

        when(manager.isEnabledAsync("cache.enabled")).thenReturn(Mono.just(true));
        assertThat(flags.isCacheEnabled()).isTrue();

        when(manager.isEnabledAsync("cache.enabled")).thenReturn(Mono.just(false));
        assertThat(flags.isCacheEnabled()).isFalse();

        when(manager.isEnabledAsync("cache.enabled")).thenReturn(Mono.empty());
        assertThat(flags.isCacheEnabled()).isFalse();
    }
}
