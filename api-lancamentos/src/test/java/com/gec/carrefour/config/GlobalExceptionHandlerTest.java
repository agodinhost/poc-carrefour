package com.gec.carrefour.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.gec.commons.exceptions.IdempotenciaConflitoException;
import com.gec.commons.exceptions.RecursoNaoEncontradoException;
import com.gec.commons.exceptions.RegraNegocioException;

import com.azure.cosmos.CosmosException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;

@DisplayName("GlobalExceptionHandler tests")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void deveTratarMethodArgumentNotValid() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(new FieldError("req", "valor", "inválido")));

        ProblemDetail pd = handler.handleMethodArgumentNotValid(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getTitle()).isEqualTo("Erro de Validação de Dados");

        /* Ensure the response contains additional properties. */
        Map<String, Object> properties =
                Objects.requireNonNull(pd.getProperties());

        assertThat(properties)
                .containsKey("invalidParams");

        /* Validate the field errors returned by the handler. */
        assertThat(properties.get("invalidParams"))
                .isEqualTo(Map.of(
                        "valor", List.of("inválido")
                ));
    }

    @Test
    void deveTratarConstraintViolation() {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("comercianteId");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("obrigatório");
        ConstraintViolationException ex = new ConstraintViolationException(Set.of(violation));

        ProblemDetail pd = handler.handleConstraintViolation(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getTitle()).isEqualTo("Parâmetro Inválido");
        assertThat((Map<String, String>) pd.getProperties().get("invalidParams"))
                .containsEntry("comercianteId", "obrigatório");
    }

    @SuppressWarnings("unused")
    private void metodoComCabecalho(String header) {
    }

    @Test
    void deveTratarCabecalhoAusente() throws Exception {
        MethodParameter parameter = new MethodParameter(
                GlobalExceptionHandlerTest.class.getDeclaredMethod("metodoComCabecalho", String.class), 0);
        MissingRequestHeaderException ex = new MissingRequestHeaderException("Idempotency-Key", parameter);

        ProblemDetail pd = handler.handleMissingRequestHeader(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getDetail()).contains("Idempotency-Key");
    }

    @Test
    void deveTratarParametroAusente() {
        MissingServletRequestParameterException ex =
                new MissingServletRequestParameterException("data", "String");

        ProblemDetail pd = handler.handleMissingServletRequestParameter(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getDetail()).contains("data");
    }

    @Test
    void deveTratarJsonInvalido() {
        ProblemDetail pd = handler.handleHttpMessageNotReadable(mock(HttpMessageNotReadableException.class));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getTitle()).isEqualTo("Invalid JSON document");
    }

    @Test
    void deveTratarExcecoesDeDominio() {
        ProblemDetail notFound = handler.handleRecursoNaoEncontrado(new RecursoNaoEncontradoException("nao achou"));
        assertThat(notFound.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(notFound.getDetail()).isEqualTo("nao achou");

        ProblemDetail regra = handler.handleRegraNegocio(new RegraNegocioException("regra"));
        assertThat(regra.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY.value());
        assertThat(regra.getDetail()).isEqualTo("regra");

        ProblemDetail conflito = handler.handleIdempotenciaConflito(new IdempotenciaConflitoException("dup"));
        assertThat(conflito.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(conflito.getDetail()).isEqualTo("dup");
    }

    @Test
    void deveTratarCodigosDoCosmos() {
        assertCosmos(409, HttpStatus.CONFLICT.value());
        assertCosmos(429, HttpStatus.TOO_MANY_REQUESTS.value());
        assertCosmos(404, HttpStatus.NOT_FOUND.value());
        assertCosmos(500, HttpStatus.INTERNAL_SERVER_ERROR.value());
    }

    private void assertCosmos(int codigo, int statusEsperado) {
        CosmosException ex = mock(CosmosException.class);
        when(ex.getStatusCode()).thenReturn(codigo);
        when(ex.getSubStatusCode()).thenReturn(1001);

        ProblemDetail pd = handler.handleCosmosException(ex);

        assertThat(pd.getStatus()).isEqualTo(statusEsperado);
        assertThat(pd.getProperties()).containsEntry("cosmosSubStatusCode", 1001);
    }

    @Test
    void deveTratarExcecaoGenerica() {
        ProblemDetail pd = handler.handleGenericException(new IllegalStateException("boom"));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(pd.getTitle()).isEqualTo("Erro Interno do Servidor");
    }
}
