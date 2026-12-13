package com.gec.carrefour.exceptions;

import static org.slf4j.helpers.MessageFormatter.basicArrayFormat;
import static org.slf4j.helpers.MessageFormatter.getThrowableCandidate;

/**
 * <p>Lançada quando uma consulta no Hot Tier (Cosmos DB) ou Cold Tier (ADLS Gen2) busca um recurso inexistente (HTTP 404 Not Found).</p>
 * <p>USEs "org.slf4j:slf4j-api:2.0.17" for messaging format.</p>
 */
public class RecursoNaoEncontradoException extends RuntimeException {

    /**
     * <p>Single message constructor.</p>
     *
     * @param message the single message exception.
     */
    public RecursoNaoEncontradoException(String message) {
        super(message);
    }

    /**
     * <p>Wrapped throwable constructor.</p>
     *
     * @param throwable the wrapped throwable exception.
     */
    public RecursoNaoEncontradoException(Throwable throwable) {
        super(throwable.getMessage(), throwable);
    }

    /**
     * <p>Formated message with placeholders constructor.</p>
     *
     * @param message the message with placeholders '{}'.
     * @param args    the placeholder arguments to format with or without a wrapped throwable AT THE END.
     */
    public RecursoNaoEncontradoException(String message, Object... args) {
        super(basicArrayFormat(message, args), getThrowableCandidate(args));
    }
}
