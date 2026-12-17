package com.gec.commons;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * <p>XObjValidator tests.</p>
 */
public class XObjValidatorTest {

    private static final String NULL_MESSAGE = "object não pode ser null";
    private static final String NOT_BLANK_MESSAGE = "name is required";
    private static final String MIN_MESSAGE = "age must be at least 1";
    private static final String OTHER_MESSAGE = "other";
    private static final String NOT_NULL_MESSAGE = "email is required";

    private static class Sample {

        @NotBlank(message = NOT_BLANK_MESSAGE)
        private String name;

        @Min(value = 1, message = MIN_MESSAGE)
        private int age;

        Sample(String name, int age) {
            this.name = name;
            this.age = age;
        }

        public String getName() {
            return name;
        }

        public int getAge() {
            return age;
        }
    }

    private static class Product {

        @NotNull(message = NOT_NULL_MESSAGE)
        private String email;

        Product(String email) {
            this.email = email;
        }

        public String getEmail() {
            return email;
        }
    }

    private static XObjValidator newValidator() {
        return new XObjValidator();
    }

    @Test
    @DisplayName("XObjValidator default constructor creates a validator")
    public void defaultConstructorCreatesValidator() {
        XObjValidator validator = newValidator();
        assertNotNull(validator);
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator constructor with factory creates a validator")
    public void factoryConstructorCreatesValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        XObjValidator validator = new XObjValidator(factory);
        assertNotNull(validator);
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator constructor rejects a null factory")
    public void factoryConstructorRejectsNull() {
        assertThrows(NullPointerException.class, () -> new XObjValidator(null));
    }

    @Test
    @DisplayName("XObjValidator valid object has no violations")
    public void validObjectHasNoViolations() {
        XObjValidator validator = newValidator();
        Sample sample = new Sample("Maria", 30);

        assertTrue(validator.isValid(sample));
        assertTrue(validator.validate(sample).isEmpty());
        assertDoesNotThrow(() -> validator.validateOrThrow(sample));
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator invalid object reports its violations")
    public void invalidObjectReportsViolations() {
        XObjValidator validator = newValidator();
        Sample sample = new Sample("", 0);

        Set<ConstraintViolation<Sample>> violations = validator.validate(sample);

        assertFalse(validator.isValid(sample));
        assertEquals(2, violations.size());
        Set<String> paths = violations.stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("name"));
        assertTrue(paths.contains("age"));
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator validateOrThrow throws on violations")
    public void validateOrThrowThrowsOnViolations() {
        XObjValidator validator = newValidator();
        Sample sample = new Sample("", 0);

        ConstraintViolationException exception = assertThrows(ConstraintViolationException.class,
                () -> validator.validateOrThrow(sample));

        assertEquals(2, exception.getConstraintViolations().size());
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator null object is rejected")
    public void nullObjectIsRejected() {
        XObjValidator validator = newValidator();

        NullPointerException validateError = assertThrows(NullPointerException.class,
                () -> validator.validate(null));
        NullPointerException isValidError = assertThrows(NullPointerException.class,
                () -> validator.isValid(null));
        NullPointerException throwError = assertThrows(NullPointerException.class,
                () -> validator.validateOrThrow(null));

        assertEquals(NULL_MESSAGE, validateError.getMessage());
        assertEquals(NULL_MESSAGE, isValidError.getMessage());
        assertEquals(NULL_MESSAGE, throwError.getMessage());
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator hasNoViolations and hasViolations")
    public void hasNoViolationsAndHasViolations() {
        XObjValidator validator = newValidator();
        Sample valid = new Sample("Maria", 30);
        Sample invalid = new Sample("", 0);

        assertTrue(validator.hasNoViolations(valid));
        assertFalse(validator.hasViolations(valid));
        assertFalse(validator.hasNoViolations(invalid));
        assertTrue(validator.hasViolations(invalid));
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator hasViolationsAny checks any message")
    public void hasViolationsAnyChecksAnyMessage() {
        XObjValidator validator = newValidator();
        Sample invalid = new Sample("", 0);

        assertTrue(validator.hasViolationsAny(invalid, NOT_BLANK_MESSAGE));
        assertTrue(validator.hasViolationsAny(invalid, OTHER_MESSAGE, MIN_MESSAGE));
        assertFalse(validator.hasViolationsAny(invalid, OTHER_MESSAGE));
        assertFalse(validator.hasViolationsAny(invalid));
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator hasViolationsAll checks all messages")
    public void hasViolationsAllChecksAllMessages() {
        XObjValidator validator = newValidator();
        Sample invalid = new Sample("", 0);

        assertTrue(validator.hasViolationsAll(invalid, NOT_BLANK_MESSAGE, MIN_MESSAGE));
        assertTrue(validator.hasViolationsAll(invalid, MIN_MESSAGE, NOT_BLANK_MESSAGE));
        assertFalse(validator.hasViolationsAll(invalid, NOT_BLANK_MESSAGE, OTHER_MESSAGE));
        assertTrue(validator.hasViolationsAll(invalid));
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator hasViolationsExact checks exact messages")
    public void hasViolationsExactChecksExactMessages() {
        XObjValidator validator = newValidator();
        Sample invalid = new Sample("", 0);

        assertTrue(validator.hasViolationsExact(invalid, NOT_BLANK_MESSAGE, MIN_MESSAGE));
        assertTrue(validator.hasViolationsExact(invalid, MIN_MESSAGE, NOT_BLANK_MESSAGE));
        assertFalse(validator.hasViolationsExact(invalid, NOT_BLANK_MESSAGE));
        assertFalse(validator.hasViolationsExact(invalid, NOT_BLANK_MESSAGE, MIN_MESSAGE, OTHER_MESSAGE));
        assertTrue(validator.hasViolationsExact(new Sample("Maria", 30)));
        assertDoesNotThrow(() -> validator.close());
    }

    @Test
    @DisplayName("XObjValidator validates a second fixture type")
    public void validatesSecondFixture() {
        XObjValidator validator = newValidator();
        Product valid = new Product("a@b.com");
        Product invalid = new Product(null);

        assertTrue(validator.isValid(valid));
        assertFalse(validator.isValid(invalid));
        assertTrue(validator.hasViolationsAny(invalid, NOT_NULL_MESSAGE));
        assertDoesNotThrow(() -> validator.close());
    }
}