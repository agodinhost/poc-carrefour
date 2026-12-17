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

public final class XObjValidator implements AutoCloseable {

    private final ValidatorFactory factory;
    private final Validator validator;

    public XObjValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    public XObjValidator(ValidatorFactory factory) {
        this.factory = Objects.requireNonNull(factory, "factory cannot be null");
        validator = factory.getValidator();
    }

    public <T> Set<ConstraintViolation<T>> validate(T object) {
        final var objectC = Objects.requireNonNull(object, "object não pode ser null");
        return validator.validate(objectC);
    }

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
     */
    public <T> boolean hasViolationsExact(T dto, String... messages) {
        final var violations = validate(dto);
        final var listV = violations.stream().map(ConstraintViolation::getMessage).toList();
        final var listM = Arrays.stream(messages).toList();
        return listV.size() == listM.size() && new HashSet<>(listV).containsAll(listM);
    }

    @Override
    public void close() {
        factory.close();
    }
}