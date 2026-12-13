package com.gec.carrefour.exceptions;


import static org.slf4j.helpers.MessageFormatter.basicArrayFormat;
import static org.slf4j.helpers.MessageFormatter.getThrowableCandidate;

/**
 * <p>Lançada quando ocorre um conflito de re-submissão com payload divergente ou violação de contrato de idempotência (HTTP 409 Conflict).</p>
 * <p>USEs "org.slf4j:slf4j-api:2.0.17" for messaging format.</p>
 */
public class IdempotenciaConflitoException extends RuntimeException {

    /**
     * <p>Single message constructor.</p>
     *
     * @param message the single message exception.
     */
    public IdempotenciaConflitoException(String message) {
        super(message);
    }

    /**
     * <p>Wrapped throwable constructor.</p>
     *
     * @param throwable the wrapped throwable exception.
     */
    public IdempotenciaConflitoException(Throwable throwable) {
        super(throwable.getMessage(), throwable);
    }

    /**
     * <p>Formated message with placeholders constructor.</p>
     *
     * @param message the message with placeholders '{}'.
     * @param args    the placeholder arguments to format with or without a wrapped throwable AT THE END.
     */
    public IdempotenciaConflitoException(String message, Object... args) {
        super(basicArrayFormat(message, args), getThrowableCandidate(args));
    }
}
