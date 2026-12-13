package com.gec.carrefour.exceptions;

import static org.slf4j.helpers.MessageFormatter.basicArrayFormat;
import static org.slf4j.helpers.MessageFormatter.getThrowableCandidate;

/**
 * <p>Lançada para violações de validações de negócio, como valores monetários inconsistentes (HTTP 422 Unprocessable Entity).</p>
 * <p>USEs "org.slf4j:slf4j-api:2.0.17" for messaging format.</p>
 */
public class RegraNegocioException extends RuntimeException {

    /**
     * <p>Single message constructor.</p>
     *
     * @param message the single message exception.
     */
    public RegraNegocioException(String message) {
        super(message);
    }

    /**
     * <p>Wrapped throwable constructor.</p>
     *
     * @param throwable the wrapped throwable exception.
     */
    public RegraNegocioException(Throwable throwable) {
        super(throwable.getMessage(), throwable);
    }

    /**
     * <p>Formated message with placeholders constructor.</p>
     *
     * @param message the message with placeholders '{}'.
     * @param args    the placeholder arguments to format with or without a wrapped throwable AT THE END.
     */
    public RegraNegocioException(String message, Object... args) {
        super(basicArrayFormat(message, args), getThrowableCandidate(args));
    }
}
