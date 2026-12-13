package com.gec.carrefour.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração do OpenAPI 3 (Swagger).
 * <p>
 * A documentação fica disponível em {@code /swagger-ui.html} e o contrato JSON em {@code /v3/api-docs}.
 * </p>
 */
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    /**
     * Metadados do contrato OpenAPI exposto pelo Swagger UI.
     *
     * @param applicationName nome da aplicação, lido de {@code spring.application.name}.
     * @param applicationVersion versão do build, lida de {@code gradle.properties}.
     * @return o documento OpenAPI base da aplicação.
     */
    @Bean
    public OpenAPI apiLancamentosOpenAPI(
            @Value("${spring.application.name:poc-carrefour}") String applicationName,
            @Value("${version:0.0.1-SNAPSHOT}") String applicationVersion
    ) {
        return new OpenAPI().info(new Info()
                .title("API de Lançamentos - " + applicationName)
                .version(applicationVersion)
                .description("""
                        API de Controle de Lançamentos (Position Keeping) e Saldo Consolidado Diário.

                        - POST /v1/lancamentos: gravação imutável com Idempotency-Key (201 Created ou 200 OK).
                        - GET /v1/lancamentos: extrato paginado do Hot Tier (até 365 dias).
                        - GET /v1/saldos/consolidado: saldo diário consolidado por comerciante e data.
                        """)
                .contact(new Contact().name("GEC"))
                .license(new License().name("Proprietary")));
    }
}
