package com.gec.carrefour.helpers;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;

import java.util.Arrays;
import java.util.Objects;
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
        final var field = exception.getPath().stream()
                .map(JsonMappingException.Reference::getFieldName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("."));

        final var allowedValues = Arrays.stream(
                        exception.getTargetType().getEnumConstants()
                )
                .map(value -> ((Enum<?>) value).name())
                .collect(Collectors.joining(", "));

        return String.format(
                "Invalid value '%s' for field '%s'. Allowed values: [%s].",
                exception.getValue(),
                field,
                allowedValues
        );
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
