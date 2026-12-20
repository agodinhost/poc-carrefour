package com.gec.carrefour.helpers;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;

import java.util.Arrays;
import java.util.stream.Collectors;

public final class XJsonExceptionHelper {

    private static final String DEFAULT_MESSAGE =
            "The request body contains malformed or invalid JSON.";

    private XJsonExceptionHelper() {
        // Utility class.
    }

    /**
     * Extracts a user-friendly error message from a JSON
     * deserialization exception.
     *
     * @param exception the exception raised during deserialization.
     * @return a safe error description suitable for an HTTP response.
     */
    public static String getUserFriendlyDetail(
            Throwable exception
    ) {
        Throwable cause = exception;

        while (cause != null) {
            /*
             * A ordem importa: InvalidFormatException e UnrecognizedPropertyException são especializações
             * de MismatchedInputException. Portanto, precisam ser verificadas primeiro
             */
            if(cause instanceof InvalidFormatException ex) {
                return getInvalidFormatDetail(ex);
            }
            if(cause instanceof ValueInstantiationException ex && isEnumType(ex)) {
                return getInvalidEnumCreatorDetail(ex);
            }
            if(cause instanceof UnrecognizedPropertyException ex) {
                return getUnknownPropertyDetail(ex);
            }
            if(cause instanceof MismatchedInputException ex) {
                return getMismatchedInputDetail(ex);
            }
            if(cause instanceof JsonParseException) {
                return "Malformed JSON document.";
            }
            cause = cause.getCause();
        }

        return DEFAULT_MESSAGE;
    }

    /**
     * Describes an invalid value supplied for a JSON property.
     */
    private static String getInvalidFormatDetail(
            InvalidFormatException ex
    ) {
        if(ex.getTargetType().isEnum()) {
            return getInvalidEnumDetail(ex);
        }

        String field = getFieldPath(ex);

        return String.format(
                "Invalid value for field '%s'. Expected type: %s.",
                field,
                ex.getTargetType().getSimpleName()
        );
    }

    /**
     * Builds a descriptive error message for an invalid enum value.
     *
     * @param exception the Jackson invalid format exception.
     * @return the invalid field, received value and allowed values.
     */
    private static String getInvalidEnumDetail(
            InvalidFormatException exception
    ) {
        return buildInvalidEnumDetail(
                exception.getTargetType(),
                getFieldPath(exception),
                String.valueOf(exception.getValue())
        );
    }

    /**
     * Builds a descriptive error message for an invalid enum value rejected
     * by a {@code @JsonCreator} factory method.
     * <p>
     * When an enum has a {@code @JsonCreator} that throws
     * {@link IllegalArgumentException} (for example {@code Moeda.fromCodigo}),
     * Jackson wraps it in a {@link ValueInstantiationException} instead of an
     * {@link InvalidFormatException}. The raw value is taken from the cause message.
     *
     * @param exception the Jackson value instantiation exception.
     * @return the invalid field, received value and allowed values.
     */
    private static String getInvalidEnumCreatorDetail(
            ValueInstantiationException exception
    ) {
        return buildInvalidEnumDetail(
                exception.getType().getRawClass(),
                getFieldPath(exception),
                extractReceivedValue(exception)
        );
    }

    private static boolean isEnumType(
            ValueInstantiationException exception
    ) {
        return exception.getType() != null && exception.getType().isEnumType();
    }

    private static String buildInvalidEnumDetail(
            Class<?> enumType,
            String field,
            String receivedValue
    ) {
        final var allowedValues = Arrays.stream(enumType.getEnumConstants())
                .map(value -> ((Enum<?>) value).name())
                .collect(Collectors.joining(", "));

        return String.format(
                "Invalid value '%s' for field '%s'. Allowed values: [%s].",
                receivedValue,
                field,
                allowedValues
        );
    }

    /**
     * Extracts the rejected raw value from the message of the creator exception.
     * The enum creators format their message as {@code "...: <value>"}.
     */
    private static String extractReceivedValue(
            ValueInstantiationException exception
    ) {
        Throwable cause = exception.getCause();
        if(cause == null || cause.getMessage() == null) {
            return exception.getOriginalMessage();
        }

        String message = cause.getMessage();
        int separator = message.lastIndexOf(": ");
        if(separator >= 0 && separator + 2 < message.length()) {
            return message.substring(separator + 2).trim();
        }
        return message.trim();
    }

    /**
     * Describes an unexpected JSON property.
     * <p>
     * Atenção: esse tratamento só será acionado se o Jackson estiver configurado para rejeitar propriedades desconhecidas.
     *
     * <pre><code>
     * FAIL_ON_UNKNOWN_PROPERTIES = false
     * </code></pre>
     */
    private static String getUnknownPropertyDetail(
            UnrecognizedPropertyException ex
    ) {
        return String.format(
                "Unknown JSON property '%s'.",
                ex.getPropertyName()
        );
    }

    /**
     * Describes a JSON value that cannot be mapped to its expected type.
     */
    private static String getMismatchedInputDetail(
            MismatchedInputException ex
    ) {
        String field = getFieldPath(ex);

        return field.isBlank() ?
                "Invalid JSON structure." :
                String.format("Invalid JSON structure for field '%s'.", field);
    }

    /**
     * Extracts the JSON property path associated with a mapping error.
     */
    private static String getFieldPath(
            JsonMappingException ex
    ) {
        return ex.getPath().stream()
                .map(ref -> ref.getFieldName() != null ?
                        ref.getFieldName() :
                        "[" + ref.getIndex() + "]")
                .collect(Collectors.joining("."));
    }
}
