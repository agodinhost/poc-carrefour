package com.gec.carrefour.config;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;
import static com.gec.commons.XObjMapper.createObjectMapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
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

    public final int instanceId;
    private final Logger log;

    /**
     * <p>DI Constructor.</p>
     */
    public ObjectMapperBean() {
        this.instanceId = getInstanceId(ObjectMapperBean.class);
        this.log = createLogger(ObjectMapperBean.class);
        log.info("#{}", instanceId);
    }

    @Bean("objectMapper")
    public ObjectMapper objectMapper() {
        final ObjectMapper objMapper;
        log.debug("#{}, creating the Object Mapper ...", instanceId);
        objMapper = createObjectMapper();
        log.info("#{}, Object Mapper created.", instanceId);
        return objMapper;
    }
}