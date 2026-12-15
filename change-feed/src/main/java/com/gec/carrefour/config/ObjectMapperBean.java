package com.gec.carrefour.config;

import static com.gec.commons.XJson.getObjectMapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p>Jackson Object Mapper Bean. The object mapper provide json to object and object to json
 * serialization/deserialization functionalities.</p>
 *
 * <p>The Object Mapper used in all other applications MUST share the same configuration
 * in order to ensure that all it's JSON strings are compatible for serialization / deserialization.
 * That's why we are using the shared getObjectMapper method to centralize it's configuration.</p>
 *
 * <p>This bean is ALSO used internally by the spring boot framework itself.</p>
 */
@Configuration(proxyBeanMethods = false)
public class ObjectMapperBean {

    private final ObjectMapper om;

    public ObjectMapperBean() {
        this.om = getObjectMapper();
        // ANTIGO org.zalando.problem.jackson.ProblemModule.
        // this.om.registerModule(new ProblemModule());
        // o Jackson do Spring já sabe serializar isso e usa.
        // org.springframework.http.ProblemDetail.
    }

    @Bean("objectMapper")
    public ObjectMapper objectMapper() {
        return om.copy();
    }
}