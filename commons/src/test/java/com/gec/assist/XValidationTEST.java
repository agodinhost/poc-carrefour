package com.gec.assist;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

/**
 * <p>Test Validation, internal.</p>
 *
 * <p>This class requires the libraries:</p>
 *
 * <pre>{@code
 *   // JSR 380 - Bean Validation API, reference implementation.
 *   testImplementation 'org.hibernate.validator:hibernate-validator:8.0.2.Final'
 *   // Hibernate Validator EL.
 *   testImplementation 'org.glassfish:jakarta.el:4.0.2'
 * }</pre>
 */
public final class XValidationTEST {

    private static final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    /**
     * <p>The provided type has no violations?</p>
     *
     * @param <T> the data type of the dto parameter.
     * @param dto the type to validate.
     * @return boolean with true for no violations and false for with violations.
     */
    public static <T> boolean hasNoViolations(T dto) {
        final Set<ConstraintViolation<T>> violations = validator.validate(dto);
        System.out.println(violations.toString());
        return violations.isEmpty();
    }

    /**
     * <p>The provided type has any violations?</p>
     *
     * @param <T> the data type of the dto parameter.
     * @param dto the type to validate.
     * @return boolean with true for any violations and false for no violations.
     */
    public static <T> boolean hasViolations(T dto) {
        return !hasNoViolations(dto);
    }

    /**
     * <p>The provided type violations, if any, has any of these messages?</p>
     *
     * @param <T>      the data type of the dto parameter.
     * @param dto      the type to validate.
     * @param messages the varargs violation messages to check.
     * @return boolean with true if the type violations has any message or false otherwise.
     */
    public static <T> boolean hasViolationsAny(T dto, String... messages) {
        final Set<ConstraintViolation<T>> violations = validator.validate(dto);
        final List<String> listV = violations.stream().map(ConstraintViolation::getMessage).toList();
        //System.out.println(listV.toString());
        final List<String> listM = Arrays.stream(messages).toList();
        return !Collections.disjoint(listV, listM);
    }

    /**
     * <p>The provided type violations, if any, has all these messages? in any order.</p>
     *
     * @param <T>      the data type of the dto parameter.
     * @param dto      the type to validate.
     * @param messages the varargs violation messages.
     * @return boolean with true if the type violations has all messages or false otherwise.
     */
    public static <T> boolean hasViolationsAll(T dto, String... messages) {
        final Set<ConstraintViolation<T>> violations = validator.validate(dto);
        final List<String> listV = violations.stream().map(ConstraintViolation::getMessage).toList();
        //System.out.println(listV.toString());
        final List<String> listM = Arrays.stream(messages).toList();
        return listV.containsAll(listM);
    }

    /**
     * <p>The provided type violations, if any, has all these exact messages? in any order.</p>
     *
     * @param <T>      the data type of the dto parameter.
     * @param dto      the type to validate.
     * @param messages the varargs violation messages.
     * @return boolean with true if the type violations has all exact messages or false otherwise.
     */
    public static <T> boolean hasViolationsExact(T dto, String... messages) {
        final Set<ConstraintViolation<T>> violations = validator.validate(dto);
        final List<String> listV = violations.stream().map(ConstraintViolation::getMessage).toList();
        System.out.println(listV.toString());
        final List<String> listM = Arrays.stream(messages).toList();
        return listV.size() == listM.size() && listV.containsAll(listM);
    }
}
