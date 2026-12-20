package com.gec.carrefour.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.gec.carrefour.dtos.LancamentoRequest;
import com.gec.commons.XObjMapper;
import com.gec.commons.domain.Moeda;
import com.gec.commons.exceptions.IdempotenciaConflitoException;
import com.gec.commons.exceptions.RecursoNaoEncontradoException;
import com.gec.commons.exceptions.RegraNegocioException;

import com.azure.cosmos.CosmosException;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;

@DisplayName("GlobalExceptionHandler tests")
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class GlobalExceptionHandlerTest {

    private static final String CORRELATION_ID = "trace-test";

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @BeforeEach
    void setUp() {
        MDC.put(CorrelationIdFilter.MDC_KEY, CORRELATION_ID);
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    private static void assertHasTimestamp(ProblemDetail pd) {
        Map<String, Object> properties = Objects.requireNonNull(pd.getProperties());
        assertThat(properties).containsKey("timestamp");
        assertThat(properties).containsEntry("correlationId", CORRELATION_ID);
    }

    /* ------------------------------------------------------------------
     * correlationId no ProblemDetail
     * ------------------------------------------------------------------ */

    @Test
    void deveIncluirCorrelationIdNoProblemDetail() {
        MDC.put(CorrelationIdFilter.MDC_KEY, "trace-123");

        ProblemDetail pd = handler.handleRegraNegocio(new RegraNegocioException("regra"));

        assertThat(pd.getProperties()).containsEntry("correlationId", "trace-123");
    }

    @Test
    void deveOmitirCorrelationIdQuandoAusenteNoMdc() {
        MDC.clear();

        ProblemDetail pd = handler.handleRegraNegocio(new RegraNegocioException("regra"));

        assertThat(Objects.requireNonNull(pd.getProperties()))
                .containsKey("timestamp")
                .doesNotContainKey("correlationId");
    }

    /* ------------------------------------------------------------------
     * MethodArgumentNotValidException (@Valid @RequestBody)
     * ------------------------------------------------------------------ */

    @Test
    void deveTratarMethodArgumentNotValid() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(new FieldError("req", "valor", "inválido")));

        ProblemDetail pd = handler.handleMethodArgumentNotValid(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getTitle()).isEqualTo("Erro de Validação de Dados");
        assertThat(pd.getType()).hasToString("urn:problem-type:bad-request");
        assertHasTimestamp(pd);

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
    void deveTratarMethodArgumentNotValidComMultiplosCamposEMensagens() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(
                new FieldError("req", "comercianteId", "obrigatório"),
                new FieldError("req", "valor", "mínimo 0.01"),
                new FieldError("req", "valor", "máximo 2 casas decimais")
        ));

        ProblemDetail pd = handler.handleMethodArgumentNotValid(ex);

        Map<String, List<String>> invalidParams = castInvalidParams(pd);
        assertThat(invalidParams).containsEntry("comercianteId", List.of("obrigatório"));
        assertThat(invalidParams).containsEntry("valor", List.of("mínimo 0.01", "máximo 2 casas decimais"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, List<String>> castInvalidParams(ProblemDetail pd) {
        return (Map<String, List<String>>) Objects.requireNonNull(pd.getProperties()).get("invalidParams");
    }

    /* ------------------------------------------------------------------
     * MethodArgumentTypeMismatchException (query/path conversion errors)
     * ------------------------------------------------------------------ */

    @Test
    @SuppressFBWarnings(
            value = "NP_NONNULL_PARAM_VIOLATION",
            justification = "Null is intentionally passed to verify validation behavior."
    )
    void deveTratarTipoDeParametroInvalido() {
        MethodArgumentTypeMismatchException ex =
                new MethodArgumentTypeMismatchException("abc", Integer.class, "pagina", null, null);

        ProblemDetail pd = handler.handleMethodArgumentTypeMismatch(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getTitle()).isEqualTo("Invalid Request Parameter");
        assertThat(pd.getType()).hasToString("urn:problem-type:invalid-parameter");
        assertThat(pd.getDetail()).contains("pagina");
        assertHasTimestamp(pd);
    }

    @Test
    @SuppressFBWarnings(
            value = "NP_NONNULL_PARAM_VIOLATION",
            justification = "Null is intentionally passed to verify validation behavior."
    )
    void deveTratarEnumInvalidoEmParametro() {
        MethodArgumentTypeMismatchException ex =
                new MethodArgumentTypeMismatchException("BTC", Moeda.class, "moeda", null, null);

        ProblemDetail pd = handler.handleMethodArgumentTypeMismatch(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getDetail())
                .contains("BTC")
                .contains("moeda")
                .contains("BRL, USD, EUR");
    }

    /* ------------------------------------------------------------------
     * ConstraintViolationException (@Validated controller parameters)
     * ------------------------------------------------------------------ */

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
        assertThat(pd.getType()).hasToString("urn:problem-type:bad-request");
        assertHasTimestamp(pd);
        assertThat((Map<String, String>) pd.getProperties().get("invalidParams"))
                .containsEntry("comercianteId", "obrigatório");
    }

    @Test
    void deveTratarMultiplasConstraintViolations() {
        ConstraintViolation<?> first = violation("consultarExtrato.pagina", "deve ser maior ou igual a 1");
        ConstraintViolation<?> second = violation("consultarExtrato.tamanhoPagina", "não pode exceder 100");
        ConstraintViolationException ex = new ConstraintViolationException(Set.of(first, second));

        ProblemDetail pd = handler.handleConstraintViolation(ex);

        Map<String, String> invalidParams =
                (Map<String, String>) Objects.requireNonNull(pd.getProperties()).get("invalidParams");
        assertThat(invalidParams)
                .containsEntry("consultarExtrato.pagina", "deve ser maior ou igual a 1")
                .containsEntry("consultarExtrato.tamanhoPagina", "não pode exceder 100");
    }

    @SuppressWarnings("unchecked")
    private static ConstraintViolation<?> violation(String propertyPath, String message) {
        ConstraintViolation<?> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn(propertyPath);
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn(message);
        return violation;
    }

    /* ------------------------------------------------------------------
     * MissingRequestHeaderException
     * ------------------------------------------------------------------ */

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
        assertThat(pd.getTitle()).isEqualTo("Cabeçalho Obrigatório Ausente");
        assertThat(pd.getType()).hasToString("urn:problem-type:missing-header");
        assertThat(pd.getDetail()).contains("Idempotency-Key");
        assertHasTimestamp(pd);
    }

    /* ------------------------------------------------------------------
     * MissingServletRequestParameterException
     * ------------------------------------------------------------------ */

    @Test
    void deveTratarParametroAusente() {
        MissingServletRequestParameterException ex =
                new MissingServletRequestParameterException("data", "String");

        ProblemDetail pd = handler.handleMissingServletRequestParameter(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getTitle()).isEqualTo("Parâmetro de Busca Ausente");
        assertThat(pd.getType()).hasToString("urn:problem-type:missing-parameter");
        assertThat(pd.getDetail()).contains("data");
        assertHasTimestamp(pd);
    }

    /* ------------------------------------------------------------------
     * HttpMessageNotReadableException (JSON / enum / type errors)
     * ------------------------------------------------------------------ */

    @Test
    void deveTratarJsonInvalidoSemCausaConhecida() {
        ProblemDetail pd = handler.handleHttpMessageNotReadable(mock(HttpMessageNotReadableException.class));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getTitle()).isEqualTo("Invalid JSON document");
        assertThat(pd.getType()).hasToString("urn:problem-type:invalid-json");
        assertThat(pd.getDetail()).isEqualTo("The request body contains malformed or invalid JSON.");
        assertHasTimestamp(pd);
    }

    @Test
    void deveTratarJsonMalformado() {
        Throwable cause = deserializationError("{\"comercianteId\":\"m1\",");
        ProblemDetail pd = handler.handleHttpMessageNotReadable(new HttpMessageNotReadableException("msg", cause));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getDetail()).isEqualTo("Malformed JSON document.");
    }

    @Test
    void deveTratarJsonComTipoLancamentoEnumInvalido() {
        Throwable cause = deserializationError(
                "{\"comercianteId\":\"m1\",\"tipoLancamento\":\"TRANSFERENCIA\",\"valor\":10,\"moeda\":\"BRL\"}");
        ProblemDetail pd = handler.handleHttpMessageNotReadable(new HttpMessageNotReadableException("msg", cause));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getTitle()).isEqualTo("Invalid JSON document");
        assertThat(pd.getDetail())
                .contains("TRANSFERENCIA")
                .contains("tipoLancamento")
                .contains("CREDITO, DEBITO");
    }

    @Test
    void deveTratarJsonComMoedaEnumInvalida() {
        Throwable cause = deserializationError(
                "{\"comercianteId\":\"m1\",\"tipoLancamento\":\"CREDITO\",\"valor\":10,\"moeda\":\"BTC\"}");
        ProblemDetail pd = handler.handleHttpMessageNotReadable(new HttpMessageNotReadableException("msg", cause));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(pd.getDetail())
                .contains("BTC")
                .contains("moeda")
                .contains("BRL, USD, EUR");
    }

    private static Throwable deserializationError(String json) {
        ObjectMapper mapper = XObjMapper.createObjectMapper();
        try {
            mapper.readValue(json, LancamentoRequest.class);
        } catch (Exception ex) {
            return ex;
        }
        throw new AssertionError("Expected deserialization to fail for: " + json);
    }

    /* ------------------------------------------------------------------
     * Domain exceptions
     * ------------------------------------------------------------------ */

    @Test
    void deveTratarExcecoesDeDominio() {
        ProblemDetail notFound = handler.handleRecursoNaoEncontrado(new RecursoNaoEncontradoException("nao achou"));
        assertThat(notFound.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(notFound.getTitle()).isEqualTo("Recurso Não Encontrado");
        assertThat(notFound.getType()).hasToString("urn:problem-type:not-found");
        assertThat(notFound.getDetail()).isEqualTo("nao achou");
        assertHasTimestamp(notFound);

        ProblemDetail regra = handler.handleRegraNegocio(new RegraNegocioException("regra"));
        assertThat(regra.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY.value());
        assertThat(regra.getTitle()).isEqualTo("Regra de Negócio Violada");
        assertThat(regra.getType()).hasToString("urn:problem-type:unprocessable-entity");
        assertThat(regra.getDetail()).isEqualTo("regra");
        assertHasTimestamp(regra);

        ProblemDetail conflito = handler.handleIdempotenciaConflito(new IdempotenciaConflitoException("dup"));
        assertThat(conflito.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(conflito.getTitle()).isEqualTo("Conflito de Idempotência");
        assertThat(conflito.getType()).hasToString("urn:problem-type:conflict");
        assertThat(conflito.getDetail()).isEqualTo("dup");
        assertHasTimestamp(conflito);
    }

    /* ------------------------------------------------------------------
     * CosmosException status mapping
     * ------------------------------------------------------------------ */

    @Test
    void deveTratarCodigosDoCosmos() {
        assertCosmos(409, HttpStatus.CONFLICT.value(), "Conflito de Registro no Cosmos DB",
                "urn:problem-type:cosmos-conflict");
        assertCosmos(429, HttpStatus.TOO_MANY_REQUESTS.value(), "Limite de Capacidade Excedido (Rate Limit)",
                "urn:problem-type:rate-limit-exceeded");
        assertCosmos(404, HttpStatus.NOT_FOUND.value(), "Documento Não Encontrado no Cosmos DB",
                "urn:problem-type:cosmos-not-found");
        assertCosmos(500, HttpStatus.INTERNAL_SERVER_ERROR.value(), "Erro de Persistência no Cosmos DB",
                "urn:problem-type:cosmos-error");
        assertCosmos(503, HttpStatus.INTERNAL_SERVER_ERROR.value(), "Erro de Persistência no Cosmos DB",
                "urn:problem-type:cosmos-error");
    }

    private void assertCosmos(int codigo, int statusEsperado, String titleEsperado, String typeEsperado) {
        CosmosException ex = mock(CosmosException.class);
        when(ex.getStatusCode()).thenReturn(codigo);
        when(ex.getSubStatusCode()).thenReturn(1001);

        ProblemDetail pd = handler.handleCosmosException(ex);

        assertThat(pd.getStatus()).isEqualTo(statusEsperado);
        assertThat(pd.getTitle()).isEqualTo(titleEsperado);
        assertThat(pd.getType()).hasToString(typeEsperado);
        assertThat(pd.getDetail()).contains(String.valueOf(codigo));
        assertThat(pd.getProperties()).containsEntry("cosmosSubStatusCode", 1001);
        assertHasTimestamp(pd);
    }

    /* ------------------------------------------------------------------
     * Generic Exception fallback
     * ------------------------------------------------------------------ */

    @Test
    void deveTratarExcecaoGenerica() {
        ProblemDetail pd = handler.handleGenericException(new IllegalStateException("boom"));

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
        assertThat(pd.getTitle()).isEqualTo("Erro Interno do Servidor");
        assertThat(pd.getType()).hasToString("urn:problem-type:internal-server-error");
        assertThat(pd.getDetail()).contains("erro interno inesperado");
        assertHasTimestamp(pd);
    }
}
