package com.gec.commons;

import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * <p>Utility class to centralize all Forecourt logger creation.</p>
 */
public final class XLog {

    /**
     * <p>Internal class counter map.</p>
     * <p>NOT synchronized.</p>
     */
    private static final Map<String, Integer> classCounter = new HashMap<>();

    /**
     * <p>Private constructor.</p>
     */
    private XLog() {
        /* private constructor, should not be instantiated! */
    }

    /**
     * <p>create a logger for a class.</p>
     */
    public static org.slf4j.Logger createLogger(Class<?> clazz) {
        return LoggerFactory.getLogger(clazz);
    }

    /**
     * <p>Get the class instance id, based on the instance count.</p>
     */
    public static int getInstanceId(Class<?> clazz) {
        final String name = clazz.getName();
        int counter = classCounter.getOrDefault(name, 0);
        classCounter.put(name, ++counter);
        return counter;
    }

    /**
     * <p>Get the class instance count.</p>
     */
    public static int getInstanceCount(Class<?> clazz) {
        final String name = clazz.getName();
        return classCounter.getOrDefault(name, 0);
    }
}
