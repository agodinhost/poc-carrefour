package com.gec.commons;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/**
 * <p>Object Validator. The validator wraps a Jakarta Bean Validation
 * {@link Validator} to check that an object has no constraint violations.</p>
 *
 * <p>The validator is not a singleton. Create one instance with the default
 * constructor, or inject a {@link ValidatorFactory} to share a factory across
 * the application.</p>
 *
 * <p>This class requires these libraries:</p>
 *
 * <pre>{@code
 *   // JSR 380 - Bean Validation API, reference implementation.
 *   api 'jakarta.validation:jakarta.validation-api:3.1.0'
 *
 *   // Hibernate Validator EL.
 *   testImplementation 'org.hibernate.validator:hibernate-validator:8.0.2.Final'
 *   testImplementation 'org.glassfish:jakarta.el:4.0.2'
 * }</pre>
 *
 * <p>Example:</p>
 *
 * <pre>{@code
 *   XObjValidator validator = new XObjValidator();
 *   boolean ok = validator.isValid(sample);
 *   if(!ok) {
 *       Set<ConstraintViolation<Sample>> violations = validator.validate(sample);
 *       System.out.println(violations);
 *   }
 * }</pre>
 */
public final class XObjValidator implements AutoCloseable {

    private final ValidatorFactory factory;
    private final Validator validator;

    /**
     * <p>Creates a validator with a new default {@link ValidatorFactory}.</p>
     */
    public XObjValidator() {
        this(Validation.buildDefaultValidatorFactory());
    }

    /**
     * <p>Creates a validator using the provided {@link ValidatorFactory}.</p>
     *
     * <p>Example:</p>
     *
     * <pre>{@code
     *   ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
     *   XObjValidator validator = new XObjValidator(factory);
     * }</pre>
     *
     * @param factory the factory used to obtain the validator.
     * @throws NullPointerException if {@code factory} is null.
     */
    public XObjValidator(ValidatorFactory factory) {
        this.factory = Objects.requireNonNull(factory, "factory cannot be null");
        validator = factory.getValidator();
    }

    /**
     * <p>Checks if the provided object has no violations.</p>
     *
     * @param <T> the data type of the object.
     * @param object the object to validate.
     * @return {@code true} if there are no violations, {@code false} otherwise.
     * @throws NullPointerException if {@code object} is null.
     */
    public <T> boolean isValid(T object) {
        return validate(object).isEmpty();
    }

    /**
     * <p>Validates the provided object and returns its violations.</p>
     *
     * @param <T> the data type of the object.
     * @param object the object to validate.
     * @return the set of constraint violations.
     * @throws NullPointerException if {@code object} is null.
     */
    public <T> Set<ConstraintViolation<T>> validate(T object) {
        final var objectC = Objects.requireNonNull(object, "object não pode ser null");
        return validator.validate(objectC);
    }

    /**
     * <p>Validates the provided object and throws if there are violations.</p>
     *
     * @param <T> the data type of the object.
     * @param object the object to validate.
     * @throws ConstraintViolationException if there are violations.
     * @throws NullPointerException if {@code object} is null.
     */
    public <T> void validateOrThrow(T object) {
        final var objectC = Objects.requireNonNull(object, "object não pode ser null");
        final var violations = validate(objectC);
        if(!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    /**
     * <p>The provided type has no violations?</p>
     *
     * @param <T> the data type of the dto parameter.
     * @param dto the type to validate.
     * @return boolean with true for no violations and false for with violations.
     * @throws NullPointerException if {@code dto} is null.
     */
    public <T> boolean hasNoViolations(T dto) {
        return validate(dto).isEmpty();
    }

    /**
     * <p>The provided type has any violations?</p>
     *
     * @param <T> the data type of the dto parameter.
     * @param dto the type to validate.
     * @return boolean with true for any violations and false for no violations.
     * @throws NullPointerException if {@code dto} is null.
     */
    public <T> boolean hasViolations(T dto) {
        return !hasNoViolations(dto);
    }

    /**
     * <p>The provided type violations, if any, has any of these messages?</p>
     *
     * @param <T>      the data type of the dto parameter.
     * @param dto      the type to validate.
     * @param messages the varargs violation messages to check.
     * @return boolean with true if the type violations has any message or false otherwise.
     * @throws NullPointerException if {@code dto} is null.
     */
    public <T> boolean hasViolationsAny(T dto, String... messages) {
        final var violations = validate(dto);
        final var listV = violations.stream().map(ConstraintViolation::getMessage).toList();
        final var listM = Arrays.stream(messages).toList();
        return !Collections.disjoint(listV, listM);
    }

    /**
     * <p>The provided type violations, if any, has all these messages? in any order.</p>
     *
     * @param <T>      the data type of the dto parameter.
     * @param dto      the type to validate.
     * @param messages the varargs violation messages.
     * @return boolean with true if the type violations has all messages or false otherwise.
     * @throws NullPointerException if {@code dto} is null.
     */
    public <T> boolean hasViolationsAll(T dto, String... messages) {
        final var violations = validate(dto);
        final var listV = violations.stream().map(ConstraintViolation::getMessage).toList();
        final var listM = Arrays.stream(messages).toList();
        return new HashSet<>(listV).containsAll(listM);
    }

    /**
     * <p>The provided type violations, if any, has all these exact messages? in any order.</p>
     *
     * @param <T>      the data type of the dto parameter.
     * @param dto      the type to validate.
     * @param messages the varargs violation messages.
     * @return boolean with true if the type violations has all exact messages or false otherwise.
     * @throws NullPointerException if {@code dto} is null.
     */
    public <T> boolean hasViolationsExact(T dto, String... messages) {
        final var violations = validate(dto);
        final var listV = violations.stream().map(ConstraintViolation::getMessage).toList();
        final var listM = Arrays.stream(messages).toList();
        return listV.size() == listM.size() && new HashSet<>(listV).containsAll(listM);
    }

    /**
     * <p>Closes the underlying {@link ValidatorFactory}.</p>
     */
    @Override
    public void close() {
        factory.close();
    }
}