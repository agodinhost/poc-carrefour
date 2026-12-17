package com.gec.commons;

import java.util.Objects;
import java.util.Set;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

public final class XObjectValidator implements AutoCloseable {

    private static XObjectValidator lastOv;
    private final ValidatorFactory factory;
    private final Validator validator;

    /**
     * <p>Private singleton constructor.</p>
     */
    private XObjectValidator() {
        /* private constructor, should not be instantiated more than once! */
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    /**
     * <p>Object Validator creation and setup.</p>
     */
    private static XObjectValidator createObjectValidator() {
        return new XObjectValidator();
    }

    /**
     * <p>Get the object validator.</p>
     */
    public static XObjectValidator get() {
        if(lastOv == null) lastOv = createObjectValidator();
        return lastOv;
    }

    public <T> boolean isValid(T object) {
        return validate(object).isEmpty();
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

    @Override
    public void close() {
        factory.close();
    }
}