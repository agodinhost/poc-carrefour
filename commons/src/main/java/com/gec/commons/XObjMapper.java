package com.gec.commons;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.module.blackbird.BlackbirdModule;

/**
 * <p>Object Mapper. The object mapper provides json to object and object to
 * json serialization and deserialization functionalities.</p>
 *
 * <p>The Object Mapper used in all applications must share the same
 * configuration, so that all JSON strings stay compatible for serialization
 * and deserialization. The {@link #createObjectMapper()} method centralizes
 * that configuration.</p>
 *
 * <p>This class requires these libraries:</p>
 *
 * <pre>{@code
 *   // Jackson json annotation support library.
 *   api 'com.fasterxml.jackson.core:jackson-annotations:2.18.3'
 *
 *   // Jackson json core and databind support libraries.
 *   api 'com.fasterxml.jackson.core:jackson-databind:2.18.3'
 *   api 'com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.18.3'
 *   api 'com.fasterxml.jackson.module:jackson-module-blackbird:2.18.3'
 * }</pre>
 *
 * <p>Example:</p>
 *
 * <pre>{@code
 *   ObjectMapper om = XObjMapper.createObjectMapper();
 *   String json = om.writeValueAsString(sample);
 *   Sample copy = om.readValue(json, Sample.class);
 * }</pre>
 */
public final class XObjMapper {

    /**
     * <p>Private constructor, so the class cannot be instantiated.</p>
     */
    private XObjMapper() {
        /* private constructor, should not be instantiated! */
    }

    /**
     * <p>Object Mapper creation and setup.</p>
     *
     * <p>Example:</p>
     *
     * <pre>{@code
     *   ObjectMapper om = XObjMapper.createObjectMapper();
     * }</pre>
     *
     * @return a new configured {@link ObjectMapper}.
     */
    public static ObjectMapper createObjectMapper() {

        final ObjectMapper om = new ObjectMapper();

        //TODO: should we check for jackson into the classpath? no, the ObjectMapper itself is already a jackson object.
        //TODO: there is anything else that should be in the class path?

        om.registerModules(
                /* use the Blackbird module, for faster serialization. */
                new BlackbirdModule(),
                /* use the Java timestamps format. */
                new JavaTimeModule()
        );
        om.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        /* DO NOT FAIL ON UNKNOWN EXTRA PROPERTIES! */
        om.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        /* DO NOT SERIALIZE EMPTY VALUES! */
        om.setSerializationInclusion(JsonInclude.Include.NON_EMPTY);

        return om;
    }
}