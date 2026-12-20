package com.gec.carrefour.config;

import static com.gec.carrefour.helpers.XJsonExceptionHelper.getUserFriendlyDetail;
import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import com.gec.commons.exceptions.IdempotenciaConflitoException;
import com.gec.commons.exceptions.RecursoNaoEncontradoException;
import com.gec.commons.exceptions.RegraNegocioException;

import com.azure.cosmos.CosmosException;
import org.slf4j.Logger;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.validation.ConstraintViolationException;

/**
 * <p>Manipulador Global de Exceções em conformidade com a RFC 7807 (Problem Details).</p>
 * <p>Utiliza a classe nativa org.springframework.http.ProblemDetail do Spring Boot 3 / Spring Framework 6.</p>
 * <p>Nota para os navegantes:</p>
 * <p>Sobre a anotação @ResponseStatus(HttpStatus.x) - exceções tratadas no RestControllerAdvice/ExceptionHandler
 * com ProblemDetail não devem levar essa anotação. Resumindo: ou você anota a exceção e não a trata aqui OU você a
 * trata aqui e não inclui a anotação.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String TIMESTAMP = "timestamp";

    public final int instanceId;
    private final Logger log;

    /**
     * <p>DI Constructor.</p>
     */
    public GlobalExceptionHandler() {
        this.instanceId = getInstanceId(GlobalExceptionHandler.class);
        this.log = createLogger(GlobalExceptionHandler.class);
        log.info("#{}", instanceId);
    }

    /**
     * Tratamento de erros de validação do corpo da requisição (@Valid @RequestBody).
     * <p>
     * Catch: {@link MethodArgumentNotValidException}, raised when a {@code @Valid @RequestBody}
     * fails Jakarta Bean Validation (for example {@code @NotBlank}, {@code @NotNull}, {@code @DecimalMin}).
     * </p>
     * <p>Example request body (blank {@code comercianteId}, zero {@code valor}):</p>
     * <pre>{@code
     * {"comercianteId": "", "tipoLancamento": "CREDITO", "valor": 0, "moeda": "BRL"}
     * }</pre>
     * <p>Example response (HTTP 400):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:bad-request",
     *   "title": "Erro de Validação de Dados",
     *   "status": 400,
     *   "detail": "Um ou mais campos da requisição possuem valores inválidos.",
     *   "invalidParams": {
     *     "comercianteId": ["O ID do comerciante (comercianteId) é obrigatório."],
     *     "valor": ["O valor do lançamento deve ser maior que zero (mínimo 0.01)."]
     *   },
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        log.warn("Erro de validação no corpo da requisição: {}", ex.getMessage());

        var problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Um ou mais campos da requisição possuem valores inválidos."
        );
        problemDetail.setTitle("Erro de Validação de Dados");
        problemDetail.setType(URI.create("urn:problem-type:bad-request"));
        problemDetail.setProperty(TIMESTAMP, Instant.now());

        /* list all errors */
        Map<String, List<String>> fieldErrors = new LinkedHashMap<>();
        for(FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors
                    .computeIfAbsent(
                            error.getField(),
                            key -> new ArrayList<>()
                    )
                    .add(error.getDefaultMessage());
        }
        problemDetail.setProperty("invalidParams", fieldErrors);

        return problemDetail;
    }

    /**
     * Handles invalid request parameter types.
     * <p>
     * Catch: {@link MethodArgumentTypeMismatchException}, raised when a query or path
     * parameter cannot be converted to the controller parameter type (for example
     * {@code int pagina} receives {@code "abc"}, or an enum parameter receives an
     * unknown value). When the target type is an enum, the response lists the allowed values.
     * </p>
     * <p>Example: {@code GET /v1/lancamentos?pagina=abc} (expected {@code int}).</p>
     * <p>Example response (HTTP 400):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:invalid-parameter",
     *   "title": "Invalid Request Parameter",
     *   "status": 400,
     *   "detail": "Invalid value for parameter 'pagina'.",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     * <p>Example with an enum parameter (expected {@code Moeda}):</p>
     * <pre>{@code
     * {
     *   "detail": "Invalid value 'BTC' for parameter 'moeda'. Allowed values: [BRL, USD, EUR]."
     * }
     * }</pre>
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException ex
    ) {
        log.warn("Tipo inválido para o parâmetro '{}': {}", ex.getName(), ex.getValue());

        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                buildTypeMismatchDetail(ex)
        );
        problem.setTitle("Invalid Request Parameter");
        problem.setType(URI.create("urn:problem-type:invalid-parameter"));
        problem.setProperty(TIMESTAMP, Instant.now());
        return problem;
    }

    /**
     * Builds the detail message for a parameter type mismatch.
     * Adds the allowed values when the expected type is an enum.
     */
    private String buildTypeMismatchDetail(MethodArgumentTypeMismatchException ex) {
        Class<?> requiredType = ex.getRequiredType();
        if(requiredType != null && requiredType.isEnum()) {
            String allowedValues = Arrays.stream(requiredType.getEnumConstants())
                    .map(value -> ((Enum<?>) value).name())
                    .collect(Collectors.joining(", "));
            return "Invalid value '%s' for parameter '%s'. Allowed values: [%s]."
                    .formatted(ex.getValue(), ex.getName(), allowedValues);
        }
        return "Invalid value for parameter '%s'.".formatted(ex.getName());
    }

    /**
     * Tratamento de erros de validação de restrições em parâmetros (@Validated / ConstraintViolationException).
     * <p>
     * Catch: {@link ConstraintViolationException}, raised when a {@code @Validated}
     * controller parameter breaks a constraint (for example {@code @Min(1)} on
     * {@code pagina}, {@code @Max(100)} on {@code tamanhoPagina}, or {@code @NotBlank}
     * on {@code comercianteId}).
     * </p>
     * <p>Example: {@code GET /v1/lancamentos?...&pagina=0}.</p>
     * <p>Example response (HTTP 400):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:bad-request",
     *   "title": "Parâmetro Inválido",
     *   "status": 400,
     *   "detail": "Um ou mais parâmetros da requisição violam as restrições definidas.",
     *   "invalidParams": {
     *     "consultarExtrato.pagina": "O número da página deve ser maior ou igual a 1."
     *   },
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        log.warn("Erro de violação de restrição em parâmetro: {}", ex.getMessage());

        var problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Um ou mais parâmetros da requisição violam as restrições definidas."
        );
        problemDetail.setTitle("Parâmetro Inválido");
        problemDetail.setType(URI.create("urn:problem-type:bad-request"));
        problemDetail.setProperty(TIMESTAMP, Instant.now());

        Map<String, String> violations = new HashMap<>();
        ex.getConstraintViolations().forEach(violation ->
                violations.put(violation.getPropertyPath().toString(), violation.getMessage())
        );
        problemDetail.setProperty("invalidParams", violations);

        return problemDetail;
    }

    /**
     * Tratamento de ausência de cabeçalho obrigatório (ex: Idempotency-Key).
     * <p>
     * Catch: {@link MissingRequestHeaderException}, raised when a required
     * {@code @RequestHeader} is not sent.
     * </p>
     * <p>Example: {@code POST /v1/lancamentos} without the {@code Idempotency-Key} header.</p>
     * <p>Example response (HTTP 400):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:missing-header",
     *   "title": "Cabeçalho Obrigatório Ausente",
     *   "status": 400,
     *   "detail": "O cabeçalho obrigatório 'Idempotency-Key' não foi informado na requisição.",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     */
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ProblemDetail handleMissingRequestHeader(MissingRequestHeaderException ex) {
        log.warn("Cabeçalho obrigatório ausente: {}", ex.getHeaderName());

        var problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                String.format("O cabeçalho obrigatório '%s' não foi informado na requisição.", ex.getHeaderName())
        );
        problemDetail.setTitle("Cabeçalho Obrigatório Ausente");
        problemDetail.setType(URI.create("urn:problem-type:missing-header"));
        problemDetail.setProperty(TIMESTAMP, Instant.now());
        return problemDetail;
    }

    /**
     * Tratamento de ausência de parâmetro de query obrigatório.
     * <p>
     * Catch: {@link MissingServletRequestParameterException}, raised when a required
     * {@code @RequestParam} is not sent.
     * </p>
     * <p>Example: {@code GET /v1/lancamentos} without the {@code comercianteId} parameter.</p>
     * <p>Example response (HTTP 400):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:missing-parameter",
     *   "title": "Parâmetro de Busca Ausente",
     *   "status": 400,
     *   "detail": "O parâmetro de busca 'comercianteId' é obrigatório.",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ProblemDetail handleMissingServletRequestParameter(MissingServletRequestParameterException ex) {
        log.warn("Parâmetro de query obrigatório ausente: {}", ex.getParameterName());

        var problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                String.format("O parâmetro de busca '%s' é obrigatório.", ex.getParameterName())
        );
        problemDetail.setTitle("Parâmetro de Busca Ausente");
        problemDetail.setType(URI.create("urn:problem-type:missing-parameter"));
        problemDetail.setProperty(TIMESTAMP, Instant.now());
        return problemDetail;
    }

    /**
     * Tratamento de request body com JSON inválido.
     * <p>
     * Catch: {@link HttpMessageNotReadableException}, raised when the request body cannot
     * be read or parsed. This includes malformed JSON, wrong field types, unknown properties,
     * and invalid enum values (both default enum parsing and enums with a {@code @JsonCreator}).
     * The detail message is built by
     * {@link com.gec.carrefour.helpers.XJsonExceptionHelper#getUserFriendlyDetail(Throwable)}.
     * </p>
     * <p>Example with an invalid enum value (HTTP 400):</p>
     * <pre>{@code
     * {"comercianteId": "m1", "tipoLancamento": "TRANSFERENCIA", "valor": 10, "moeda": "BRL", "descricao": "venda"}
     * }</pre>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:invalid-json",
     *   "title": "Invalid JSON document",
     *   "status": 400,
     *   "detail": "Invalid value 'TRANSFERENCIA' for field 'tipoLancamento'. Allowed values: [CREDITO, DEBITO].",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     * <p>Example with invalid currency:</p>
     * <pre>{@code
     * {"detail": "Invalid value 'BTC' for field 'moeda'. Allowed values: [BRL, USD, EUR]."}
     * }</pre>
     * <p>Example with malformed JSON (missing brace):</p>
     * <pre>{@code
     * {"comercianteId": "m1", "tipoLancamento": "CREDITO"
     * }</pre>
     * <pre>{@code
     * {"detail": "Malformed JSON document."}
     * }</pre>
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        log.warn("Request body com JSON inválido.");

        var problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                getUserFriendlyDetail(ex));
        problemDetail.setTitle("Invalid JSON document");
        problemDetail.setType(URI.create("urn:problem-type:invalid-json"));
        problemDetail.setProperty(TIMESTAMP, Instant.now());
        return problemDetail;
    }

    /**
     * Tratamento de Recurso Não Encontrado (HTTP 404).
     * <p>
     * Catch: {@link RecursoNaoEncontradoException}, thrown by the service layer when a
     * requested record does not exist.
     * </p>
     * <p>Example: {@code GET /v1/saldos/consolidado?comercianteId=unknown&data=2026-12-13}
     * and the service throws {@code new RecursoNaoEncontradoException("Saldo não encontrado para o comerciante unknown.")}.</p>
     * <p>Example response (HTTP 404):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:not-found",
     *   "title": "Recurso Não Encontrado",
     *   "status": 404,
     *   "detail": "Saldo não encontrado para o comerciante unknown.",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     */
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ProblemDetail handleRecursoNaoEncontrado(RecursoNaoEncontradoException ex) {
        log.info("Recurso não encontrado: {}", ex.getMessage());

        var problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );
        problemDetail.setTitle("Recurso Não Encontrado");
        problemDetail.setType(URI.create("urn:problem-type:not-found"));
        problemDetail.setProperty(TIMESTAMP, Instant.now());
        return problemDetail;
    }

    /**
     * Tratamento de Regra de Negócio Violada (HTTP 422).
     * <p>
     * Catch: {@link RegraNegocioException}, thrown by the service layer when the input
     * has a valid shape but breaks a business rule.
     * </p>
     * <p>Example: a debit that would make the balance negative. The service throws
     * {@code new RegraNegocioException("Saldo insuficiente para o lançamento.")}.</p>
     * <p>Example response (HTTP 422):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:unprocessable-entity",
     *   "title": "Regra de Negócio Violada",
     *   "status": 422,
     *   "detail": "Saldo insuficiente para o lançamento.",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     */
    @ExceptionHandler(RegraNegocioException.class)
    public ProblemDetail handleRegraNegocio(RegraNegocioException ex) {
        log.warn("Regra de negócio violada: {}", ex.getMessage());

        var problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_ENTITY,
                ex.getMessage()
        );
        problemDetail.setTitle("Regra de Negócio Violada");
        problemDetail.setType(URI.create("urn:problem-type:unprocessable-entity"));
        problemDetail.setProperty(TIMESTAMP, Instant.now());
        return problemDetail;
    }

    /**
     * Tratamento de Conflito de Idempotência (HTTP 409).
     * <p>
     * Catch: {@link IdempotenciaConflitoException}, thrown when an
     * {@code Idempotency-Key} was already used with a different payload or result.
     * </p>
     * <p>Example: {@code POST /v1/lancamentos} reuses an {@code Idempotency-Key} that is
     * already stored for another transaction. The service throws
     * {@code new IdempotenciaConflitoException("Chave de idempotência já utilizada.")}.</p>
     * <p>Example response (HTTP 409):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:conflict",
     *   "title": "Conflito de Idempotência",
     *   "status": 409,
     *   "detail": "Chave de idempotência já utilizada.",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     */
    @ExceptionHandler(IdempotenciaConflitoException.class)
    public ProblemDetail handleIdempotenciaConflito(IdempotenciaConflitoException ex) {
        log.warn("Conflito de idempotência: {}", ex.getMessage());

        var problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                ex.getMessage()
        );
        problemDetail.setTitle("Conflito de Idempotência");
        problemDetail.setType(URI.create("urn:problem-type:conflict"));
        problemDetail.setProperty(TIMESTAMP, Instant.now());
        return problemDetail;
    }

    /**
     * Tratamento padronizado para exceções de infraestrutura do Azure Cosmos DB.
     * <p>
     * Catch: {@link CosmosException}, thrown by the Cosmos DB SDK for infrastructure
     * failures. The HTTP status is mapped from the Cosmos status code:
     * </p>
     * <ul>
     *   <li>{@code 409} - conflict: HTTP 409, {@code urn:problem-type:cosmos-conflict}.</li>
     *   <li>{@code 429} - rate limit / capacity: HTTP 429, {@code urn:problem-type:rate-limit-exceeded}.</li>
     *   <li>{@code 404} - document not found: HTTP 404, {@code urn:problem-type:cosmos-not-found}.</li>
     *   <li>any other code - HTTP 500, {@code urn:problem-type:cosmos-error}.</li>
     * </ul>
     * <p>Example: a Cosmos conflict (status code 409, sub-status code 1001):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:cosmos-conflict",
     *   "title": "Conflito de Registro no Cosmos DB",
     *   "status": 409,
     *   "detail": "Falha na operação NoSQL do Cosmos DB (Código Azure: 409).",
     *   "cosmosSubStatusCode": 1001,
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     */
    @ExceptionHandler(CosmosException.class)
    public ProblemDetail handleCosmosException(CosmosException ex) {
        log.error("Exceção de infraestrutura no Azure Cosmos DB. StatusCode: {}, Message: {}",
                ex.getStatusCode(), ex.getMessage());

        HttpStatus status;
        String title;
        String typeUri;

        switch (ex.getStatusCode()) {
            case 409:
                /* TODO: já tenho um handler tratando o Idempotent key - não deveria tratar aqui novamente.
                 * O handler de CosmosException deve tratar apenas erros de infraestrutura não traduzidos.
                 */
                status = HttpStatus.CONFLICT;
                title = "Conflito de Registro no Cosmos DB";
                typeUri = "urn:problem-type:cosmos-conflict";
                break;
            case 429:
                /* TODO: distinção comum:
                 * - 429 da sua API: o cliente ultrapassou um limite estabelecido pela API.
                 * - 429 do Cosmos DB: sua infraestrutura ficou temporariamente sem capacidade para executar a operação.
                 * Para o segundo caso, eu consideraria responder 503 Service Unavailable, após esgotar as tentativas de
                 * recuperação, porque o cliente não necessariamente violou qualquer limite.
                 * Também consideraria um cabeçalho Retry-After quando houver uma estimativa confiável de espera.
                 */
                status = HttpStatus.TOO_MANY_REQUESTS;
                title = "Limite de Capacidade Excedido (Rate Limit)";
                typeUri = "urn:problem-type:rate-limit-exceeded";
                break;
            case 404:
                /* TODO: estou retornando 404 automaticamente sem saber exatamente quem falhou.
                 */
                status = HttpStatus.NOT_FOUND;
                title = "Documento Não Encontrado no Cosmos DB";
                typeUri = "urn:problem-type:cosmos-not-found";
                break;
            default:
                status = HttpStatus.INTERNAL_SERVER_ERROR;
                title = "Erro de Persistência no Cosmos DB";
                typeUri = "urn:problem-type:cosmos-error";
                break;
        }

        var problemDetail = ProblemDetail.forStatusAndDetail(
                status,
                String.format("Falha na operação NoSQL do Cosmos DB (Código Azure: %d).", ex.getStatusCode())
        );
        problemDetail.setTitle(title);
        problemDetail.setType(URI.create(typeUri));
        problemDetail.setProperty(TIMESTAMP, Instant.now());
        problemDetail.setProperty("cosmosSubStatusCode", ex.getSubStatusCode());
        return problemDetail;
    }

    // ---

    /**
     * Captura genérica para erros internos não tratados (HTTP 500).
     * <p>
     * Catch: any {@link Exception} that is not matched by a more specific handler
     * above (for example a {@link NullPointerException} or an unchecked error from a
     * dependency). The real cause is logged, and the response stays generic so internal
     * details are not exposed to the client.
     * </p>
     * <p>Example: the service throws {@code new IllegalStateException("boom")}.</p>
     * <p>Example response (HTTP 500):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:internal-server-error",
     *   "title": "Erro Interno do Servidor",
     *   "status": 500,
     *   "detail": "Ocorreu um erro interno inesperado no servidor. Por favor, tente novamente ou contate a equipe técnica.",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(Exception ex) {
        log.error("Erro interno inesperado no servidor: ", ex);

        var problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno inesperado no servidor. Por favor, tente novamente ou contate a equipe técnica."
        );
        problemDetail.setTitle("Erro Interno do Servidor");
        problemDetail.setType(URI.create("urn:problem-type:internal-server-error"));
        problemDetail.setProperty(TIMESTAMP, Instant.now());
        return problemDetail;
    }

}
