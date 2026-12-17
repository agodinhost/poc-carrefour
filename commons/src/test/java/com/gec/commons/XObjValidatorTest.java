package com.gec.commons;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * <p>XObjValidator tests.</p>
 */
public class XObjValidatorTest {

    private static final String NULL_MESSAGE = "object não pode ser null";
    private static final String NOT_BLANK_MESSAGE = "name is required";
    private static final String MIN_MESSAGE = "age must be at least 1";
    private static final String OTHER_MESSAGE = "other";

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

    @AfterAll
    static void closeValidator() {
        assertDoesNotThrow(() -> XObjValidator.getInstance().close());
    }

    @Test
    @DisplayName("XObjValidatorTest get() returns the same instance")
    public void getReturnsSingleton() {
        XObjValidator first = XObjValidator.getInstance();
        XObjValidator second = XObjValidator.getInstance();

        assertNotNull(first);
        assertSame(first, second);
    }

    @Test
    @DisplayName("XObjValidatorTest valid object has no violations")
    public void validObjectHasNoViolations() {
        XObjValidator validator = XObjValidator.getInstance();
        Sample sample = new Sample("Maria", 30);

        assertTrue(validator.isValid(sample));
        assertTrue(validator.validate(sample).isEmpty());
        assertDoesNotThrow(() -> validator.validateOrThrow(sample));
    }

    @Test
    @DisplayName("XObjValidatorTest invalid object reports its violations")
    public void invalidObjectReportsViolations() {
        XObjValidator validator = XObjValidator.getInstance();
        Sample sample = new Sample("", 0);

        Set<ConstraintViolation<Sample>> violations = validator.validate(sample);

        assertFalse(validator.isValid(sample));
        assertEquals(2, violations.size());
        Set<String> paths = violations.stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
        assertTrue(paths.contains("name"));
        assertTrue(paths.contains("age"));
    }

    @Test
    @DisplayName("XObjValidatorTest validateOrThrow throws on violations")
    public void validateOrThrowThrowsOnViolations() {
        XObjValidator validator = XObjValidator.getInstance();
        Sample sample = new Sample("", 0);

        ConstraintViolationException exception = assertThrows(ConstraintViolationException.class,
                () -> validator.validateOrThrow(sample));

        assertEquals(2, exception.getConstraintViolations().size());
    }

    @Test
    @DisplayName("XObjValidatorTest null object is rejected")
    public void nullObjectIsRejected() {
        XObjValidator validator = XObjValidator.getInstance();

        NullPointerException validateError = assertThrows(NullPointerException.class,
                () -> validator.validate(null));
        NullPointerException isValidError = assertThrows(NullPointerException.class,
                () -> validator.isValid(null));
        NullPointerException throwError = assertThrows(NullPointerException.class,
                () -> validator.validateOrThrow(null));

        assertEquals(NULL_MESSAGE, validateError.getMessage());
        assertEquals(NULL_MESSAGE, isValidError.getMessage());
        assertEquals(NULL_MESSAGE, throwError.getMessage());
    }

    @Test
    @DisplayName("XObjValidatorTest hasNoViolations and hasViolations")
    public void hasNoViolationsAndHasViolations() {
        XObjValidator validator = XObjValidator.getInstance();
        Sample valid = new Sample("Maria", 30);
        Sample invalid = new Sample("", 0);

        assertTrue(validator.hasNoViolations(valid));
        assertFalse(validator.hasViolations(valid));
        assertFalse(validator.hasNoViolations(invalid));
        assertTrue(validator.hasViolations(invalid));
    }

    @Test
    @DisplayName("XObjValidatorTest hasViolationsAny checks any message")
    public void hasViolationsAnyChecksAnyMessage() {
        XObjValidator validator = XObjValidator.getInstance();
        Sample invalid = new Sample("", 0);

        assertTrue(validator.hasViolationsAny(invalid, NOT_BLANK_MESSAGE));
        assertTrue(validator.hasViolationsAny(invalid, OTHER_MESSAGE, MIN_MESSAGE));
        assertFalse(validator.hasViolationsAny(invalid, OTHER_MESSAGE));
    }

    @Test
    @DisplayName("XObjValidatorTest hasViolationsAll checks all messages")
    public void hasViolationsAllChecksAllMessages() {
        XObjValidator validator = XObjValidator.getInstance();
        Sample invalid = new Sample("", 0);

        assertTrue(validator.hasViolationsAll(invalid, NOT_BLANK_MESSAGE, MIN_MESSAGE));
        assertTrue(validator.hasViolationsAll(invalid, MIN_MESSAGE, NOT_BLANK_MESSAGE));
        assertFalse(validator.hasViolationsAll(invalid, NOT_BLANK_MESSAGE, OTHER_MESSAGE));
    }

    @Test
    @DisplayName("XObjValidatorTest hasViolationsExact checks exact messages")
    public void hasViolationsExactChecksExactMessages() {
        XObjValidator validator = XObjValidator.getInstance();
        Sample invalid = new Sample("", 0);

        assertTrue(validator.hasViolationsExact(invalid, NOT_BLANK_MESSAGE, MIN_MESSAGE));
        assertTrue(validator.hasViolationsExact(invalid, MIN_MESSAGE, NOT_BLANK_MESSAGE));
        assertFalse(validator.hasViolationsExact(invalid, NOT_BLANK_MESSAGE));
        assertFalse(validator.hasViolationsExact(invalid, NOT_BLANK_MESSAGE, MIN_MESSAGE, OTHER_MESSAGE));
    }
}
