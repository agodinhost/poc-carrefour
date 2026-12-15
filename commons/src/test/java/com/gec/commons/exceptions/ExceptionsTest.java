package com.gec.commons.exceptions;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Domain exceptions constructors")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class ExceptionsTest {

    @Test
    void deveCriarConfigurationException() {
        RuntimeException cause = new RuntimeException("causa");
        assertThat(new ConfigurationException("msg").getMessage()).isEqualTo("msg");
        assertThat(new ConfigurationException(cause))
                .hasMessage("causa").hasCause(cause);
        assertThat(new ConfigurationException("a {} {}", 1, 2).getMessage()).isEqualTo("a 1 2");
        assertThat(new ConfigurationException("a {}", 1, cause))
                .hasMessage("a 1").hasCause(cause);
    }

    @Test
    void deveCriarIdempotenciaConflitoException() {
        RuntimeException cause = new RuntimeException("causa");
        assertThat(new IdempotenciaConflitoException("msg").getMessage()).isEqualTo("msg");
        assertThat(new IdempotenciaConflitoException(cause))
                .hasMessage("causa").hasCause(cause);
        assertThat(new IdempotenciaConflitoException("a {} {}", 1, 2).getMessage()).isEqualTo("a 1 2");
        assertThat(new IdempotenciaConflitoException("a {}", 1, cause))
                .hasMessage("a 1").hasCause(cause);
    }

    @Test
    void deveCriarRecursoNaoEncontradoException() {
        RuntimeException cause = new RuntimeException("causa");
        assertThat(new RecursoNaoEncontradoException("msg").getMessage()).isEqualTo("msg");
        assertThat(new RecursoNaoEncontradoException(cause))
                .hasMessage("causa").hasCause(cause);
        assertThat(new RecursoNaoEncontradoException("a {} {}", 1, 2).getMessage()).isEqualTo("a 1 2");
        assertThat(new RecursoNaoEncontradoException("a {}", 1, cause))
                .hasMessage("a 1").hasCause(cause);
    }

    @Test
    void deveCriarRegraNegocioException() {
        RuntimeException cause = new RuntimeException("causa");
        assertThat(new RegraNegocioException("msg").getMessage()).isEqualTo("msg");
        assertThat(new RegraNegocioException(cause))
                .hasMessage("causa").hasCause(cause);
        assertThat(new RegraNegocioException("a {} {}", 1, 2).getMessage()).isEqualTo("a 1 2");
        assertThat(new RegraNegocioException("a {}", 1, cause))
                .hasMessage("a 1").hasCause(cause);
    }
}
