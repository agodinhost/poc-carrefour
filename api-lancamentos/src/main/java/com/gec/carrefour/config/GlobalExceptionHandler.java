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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException ex
    ) {
        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Invalid value for parameter '%s'.".formatted(ex.getName())
        );
        problem.setTitle("Invalid Request Parameter");
        problem.setType(URI.create("urn:problem-type:invalid-parameter"));
        problem.setProperty(TIMESTAMP, Instant.now());
        return problem;
    }

    /**
     * Tratamento de erros de validação de restrições em parâmetros (@Validated / ConstraintViolationException).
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
