package com.gec.commons;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.module.blackbird.BlackbirdModule;

/**
 * <p>Object Mapper. The object mapper provide json to object and object to json
 * serialization/deserialization functionalities.</p>
 *
 * <p>The Object Mapper used in all other applications MUST share the same configuration
 * in order to ensure that all it's JSON strings are compatible for serialization / deserialization.
 * This is the purpose of the getObjectMapper method, to centralize it's configuration.</p>
 *
 * <p>This class requires these libraries:</p>
 *
 * <pre>{@code
 *   // Jackson json annotation support library.
 *   api 'com.fasterxml.jackson.core:jackson-annotations:2.18.3'
 *
 *   // Jackson json core e databind support libraries.
 *   api 'com.fasterxml.jackson.core:jackson-databind:2.18.3'
 *   api 'com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.18.3'
 *   api 'com.fasterxml.jackson.module:jackson-module-blackbird:2.18.3'
 * }</pre>
 */
public final class XObjMapper {

    private static ObjectMapper lastOm;

    /**
     * <p>Private singleton constructor.</p>
     */
    private XObjMapper() {
        /* private constructor, should not be instantiated! */
    }

    /**
     * <p>Object Mapper creation and setup.</p>
     */
    private static ObjectMapper createObjectMapper() {

        final ObjectMapper om = new ObjectMapper();

        //TODO: should we check for jackson into the classpath? no, the ObjectMapper itself is already a jackson ompl object.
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

    /**
     * <p>Get the object mapper.</p>
     */
    public static ObjectMapper getInstance() {
        if(lastOm == null) lastOm = createObjectMapper();
        return lastOm.copy();
    }
}
