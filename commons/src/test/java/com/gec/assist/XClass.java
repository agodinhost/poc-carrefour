package com.gec.assist;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * <p>XClass utilities.</p>
 */
public final class XClass {

    public static void hasOnlyStaticMembers(Class<?> clazz, boolean onlyFinalMembers) {

        /* Check methods. */
        for(Method method : clazz.getDeclaredMethods()) {
            /* Exclude synthetic methods (e.g., those generated for inner classes). */
            if(!method.isSynthetic()) {
                assertTrue(Modifier.isStatic(method.getModifiers()), "Method " + method.getName() + " is not static.");
            }
        }

        /* Check fields. */
        for(Field field : clazz.getDeclaredFields()) {
            assertTrue(Modifier.isStatic(field.getModifiers()), "Field " + field.getName() + " is not static.");
            /* Optionally, check for final if it's a constant. */
            if(onlyFinalMembers) {
                assertTrue(Modifier.isFinal(field.getModifiers()), "Field " + field.getName() + " is not final.");
            }
        }

        /* Check constructors (ensure only private or no public constructors). */
        for(Constructor<?> constructor : clazz.getDeclaredConstructors()) {
            assertTrue(Modifier.isPrivate(constructor.getModifiers()), "Constructor is not private.");
        }
    }
}
