package com.gec.carrefour.config;

import static com.gec.carrefour.helpers.XJsonExceptionHelper.getUserFriendlyDetail;
import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import com.gec.commons.exceptions.IdempotenciaConflitoException;
import com.gec.commons.exceptions.RecursoNaoEncontradoException;
import com.gec.commons.exceptions.RegraNegocioException;

import com.azure.cosmos.CosmosException;
import org.slf4j.Logger;
import org.slf4j.MDC;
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
 * <p>Sempre que houver um correlationId no MDC (preenchido pelo {@link CorrelationIdFilter}),
 * ele é incluído na resposta como a propriedade {@code correlationId} do ProblemDetail.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String TIMESTAMP = "timestamp";
    private static final String CORRELATION_ID = "correlationId";

    public final int instanceId;
    private final Logger log;

    /**
     * <p>Construtor para injeção de dependência.</p>
     */
    public GlobalExceptionHandler() {
        this.instanceId = getInstanceId(GlobalExceptionHandler.class);
        this.log = createLogger(GlobalExceptionHandler.class);
        log.info("#{}", instanceId);
    }

    /**
     * Tratamento de erros de validação do corpo da requisição (@Valid @RequestBody).
     * <p>
     * Captura: {@link MethodArgumentNotValidException}, lançada quando um {@code @Valid @RequestBody}
     * falha na validação do Jakarta Bean Validation (por exemplo {@code @NotBlank}, {@code @NotNull}, {@code @DecimalMin}).
     * </p>
     * <p>Exemplo de corpo da requisição ({@code comercianteId} em branco, {@code valor} zero):</p>
     * <pre>{@code
     * {"comercianteId": "", "tipoLancamento": "CREDITO", "valor": 0, "moeda": "BRL"}
     * }</pre>
     * <p>Exemplo de resposta (HTTP 400):</p>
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

        /* lista todos os erros */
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
        addCorrelationId(problemDetail);

        return problemDetail;
    }

    /**
     * Tratamento de tipos inválidos em parâmetros da requisição.
     * <p>
     * Captura: {@link MethodArgumentTypeMismatchException}, lançada quando um parâmetro de query ou path
     * não pode ser convertido para o tipo do parâmetro do controller (por exemplo
     * {@code int pagina} recebe {@code "abc"}, ou um parâmetro enum recebe um
     * valor desconhecido). Quando o tipo esperado é um enum, a resposta lista os valores permitidos.
     * </p>
     * <p>Exemplo: {@code GET /v1/lancamentos?pagina=abc} (esperado {@code int}).</p>
     * <p>Exemplo de resposta (HTTP 400):</p>
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:invalid-parameter",
     *   "title": "Invalid Request Parameter",
     *   "status": 400,
     *   "detail": "Invalid value for parameter 'pagina'.",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     * <p>Exemplo com um parâmetro enum (esperado {@code Moeda}):</p>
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
        addCorrelationId(problem);
        return problem;
    }

    /**
     * Monta a mensagem de detalhe para um tipo de parâmetro incompatível.
     * Adiciona os valores permitidos quando o tipo esperado é um enum.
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
     * Captura: {@link ConstraintViolationException}, lançada quando um parâmetro
     * {@code @Validated} do controller quebra uma restrição (por exemplo {@code @Min(1)} em
     * {@code pagina}, {@code @Max(100)} em {@code tamanhoPagina}, ou {@code @NotBlank}
     * em {@code comercianteId}).
     * </p>
     * <p>Exemplo: {@code GET /v1/lancamentos?...&pagina=0}.</p>
     * <p>Exemplo de resposta (HTTP 400):</p>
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
        addCorrelationId(problemDetail);

        return problemDetail;
    }

    /**
     * Tratamento de ausência de cabeçalho obrigatório (ex: Idempotency-Key).
     * <p>
     * Captura: {@link MissingRequestHeaderException}, lançada quando um
     * {@code @RequestHeader} obrigatório não é enviado.
     * </p>
     * <p>Exemplo: {@code POST /v1/lancamentos} sem o cabeçalho {@code Idempotency-Key}.</p>
     * <p>Exemplo de resposta (HTTP 400):</p>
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
        addCorrelationId(problemDetail);
        return problemDetail;
    }

    /**
     * Tratamento de ausência de parâmetro de query obrigatório.
     * <p>
     * Captura: {@link MissingServletRequestParameterException}, lançada quando um
     * {@code @RequestParam} obrigatório não é enviado.
     * </p>
     * <p>Exemplo: {@code GET /v1/lancamentos} sem o parâmetro {@code comercianteId}.</p>
     * <p>Exemplo de resposta (HTTP 400):</p>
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
        addCorrelationId(problemDetail);
        return problemDetail;
    }

    /**
     * Tratamento de request body com JSON inválido.
     * <p>
     * Captura: {@link HttpMessageNotReadableException}, lançada quando o corpo da requisição não pode
     * ser lido ou interpretado. Isso inclui JSON malformado, tipos de campo incorretos, propriedades desconhecidas
     * e valores de enum inválidos (tanto no parse padrão de enum quanto em enums com {@code @JsonCreator}).
     * A mensagem de detalhe é montada por
     * {@link com.gec.carrefour.helpers.XJsonExceptionHelper#getUserFriendlyDetail(Throwable)}.
     * </p>
     *
     * <p>Exemplo com valor de enum inválido (HTTP 400):</p>
     * <pre>{@code
     * {"comercianteId": "m1", "tipoLancamento": "TRANSFERENCIA", "valor": 10, "moeda": "BRL", "descricao": "venda"}
     * }</pre>
     *
     * <pre>{@code
     * {
     *   "type": "urn:problem-type:invalid-json",
     *   "title": "Invalid JSON document",
     *   "status": 400,
     *   "detail": "Invalid value 'TRANSFERENCIA' for field 'tipoLancamento'. Allowed values: [CREDITO, DEBITO].",
     *   "timestamp": "2026-12-20T12:00:00Z"
     * }
     * }</pre>
     *
     * <p>Exemplo com moeda inválida:</p>
     * <pre>{@code
     * {"detail": "Invalid value 'BTC' for field 'moeda'. Allowed values: [BRL, USD, EUR]."}
     * }</pre>
     *
     * <p>Exemplo com JSON malformado (chave ausente):</p>
     * <pre>{@code
     * {"comercianteId": "m1", "tipoLancamento": "CREDITO"}
     * }</pre>
     *
     * <p>Resposta:</p>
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
        addCorrelationId(problemDetail);
        return problemDetail;
    }

    /**
     * Tratamento de Recurso Não Encontrado (HTTP 404).
     * <p>
     * Captura: {@link RecursoNaoEncontradoException}, lançada pela camada de serviço quando um
     * registro solicitado não existe.
     * </p>
     * <p>Exemplo: {@code GET /v1/saldos/consolidado?comercianteId=unknown&data=2026-12-13}
     * e o serviço lança {@code new RecursoNaoEncontradoException("Saldo não encontrado para o comerciante unknown.")}.</p>
     * <p>Exemplo de resposta (HTTP 404):</p>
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
        addCorrelationId(problemDetail);
        return problemDetail;
    }

    /**
     * Tratamento de Regra de Negócio Violada (HTTP 422).
     * <p>
     * Captura: {@link RegraNegocioException}, lançada pela camada de serviço quando a entrada
     * tem formato válido mas quebra uma regra de negócio.
     * </p>
     * <p>Exemplo: um débito que deixaria o saldo negativo. O serviço lança
     * {@code new RegraNegocioException("Saldo insuficiente para o lançamento.")}.</p>
     * <p>Exemplo de resposta (HTTP 422):</p>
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
        addCorrelationId(problemDetail);
        return problemDetail;
    }

    /**
     * Tratamento de Conflito de Idempotência (HTTP 409).
     * <p>
     * Captura: {@link IdempotenciaConflitoException}, lançada quando uma
     * {@code Idempotency-Key} já foi usada com um payload ou resultado diferente.
     * </p>
     * <p>Exemplo: {@code POST /v1/lancamentos} reutiliza uma {@code Idempotency-Key} que já
     * está armazenada para outra transação. O serviço lança
     * {@code new IdempotenciaConflitoException("Chave de idempotência já utilizada.")}.</p>
     * <p>Exemplo de resposta (HTTP 409):</p>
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
        addCorrelationId(problemDetail);
        return problemDetail;
    }

    /**
     * Tratamento padronizado para exceções de infraestrutura do Azure Cosmos DB.
     * <p>
     * Captura: {@link CosmosException}, lançada pelo SDK do Cosmos DB para falhas de
     * infraestrutura. O status HTTP é mapeado a partir do status code do Cosmos:
     * </p>
     * <ul>
     *   <li>{@code 409} - conflito: HTTP 409, {@code urn:problem-type:cosmos-conflict}.</li>
     *   <li>{@code 429} - rate limit / capacidade: HTTP 429, {@code urn:problem-type:rate-limit-exceeded}.</li>
     *   <li>{@code 404} - documento não encontrado: HTTP 404, {@code urn:problem-type:cosmos-not-found}.</li>
     *   <li>qualquer outro código - HTTP 500, {@code urn:problem-type:cosmos-error}.</li>
     * </ul>
     * <p>Exemplo: um conflito no Cosmos (status code 409, sub-status code 1001):</p>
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
        addCorrelationId(problemDetail);
        return problemDetail;
    }

    // ---

    /**
     * Captura genérica para erros internos não tratados (HTTP 500).
     * <p>
     * Captura: qualquer {@link Exception} que não seja tratada por um handler mais específico
     * acima (por exemplo uma {@link NullPointerException} ou um erro não verificado de uma
     * dependência). A causa real é registrada no log, e a resposta permanece genérica para que
     * detalhes internos não sejam expostos ao cliente.
     * </p>
     * <p>Exemplo: o serviço lança {@code new IllegalStateException("boom")}.</p>
     * <p>Exemplo de resposta (HTTP 500):</p>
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
        addCorrelationId(problemDetail);
        return problemDetail;
    }

    /**
     * Adiciona o correlationId ao ProblemDetail quando presente no MDC.
     * O {@link CorrelationIdFilter} preenche o MDC com o valor enviado em {@code X-Correlation-Id}
     * ou com um UUID gerado quando o cabeçalho não é informado.
     */
    private static void addCorrelationId(ProblemDetail problemDetail) {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        if(correlationId != null && !correlationId.isBlank()) {
            problemDetail.setProperty(CORRELATION_ID, correlationId);
        }
    }
}
