package com.gec.carrefour.service;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

import com.gec.carrefour.dtos.ExtratoResponse;
import com.gec.carrefour.dtos.LancamentoRequest;
import com.gec.carrefour.dtos.LancamentoResponse;
import com.gec.carrefour.repository.LancamentoRepository;
import com.gec.commons.domain.Lancamento;
import com.gec.commons.exceptions.IdempotenciaConflitoException;
import com.gec.commons.exceptions.RegraNegocioException;

import com.azure.cosmos.CosmosException;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import org.slf4j.Logger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

/**
 * Serviço de aplicação responsável pelo gerenciamento de Lançamentos Financeiros (Write Side / Position Keeping).
 * <p>
 * Implementa a estratégia de gravação <b>Insert-First</b> para máxima performance no Azure Cosmos DB,
 * eliminando a leitura prévia (Read-Before-Write) nas requisições normais e capturando o conflito de chave
 * (HTTP 409 Conflict) apenas quando ocorre re-submissão idempotente.
 * </p>
 */
@Service("lancamentoService")
public class LancamentoService {

    private static final int HTTP_CONFLICT = 409;

    public final int instanceId;
    private final Logger log;
    private final LancamentoRepository lancamentoRepository;

    /**
     * <p>DI Constructor.</p>
     */
    public LancamentoService(LancamentoRepository lancamentoRepository) {
        this.instanceId = getInstanceId(LancamentoService.class);
        this.log = createLogger(LancamentoService.class);
        this.lancamentoRepository = Objects.requireNonNull(lancamentoRepository, "lancamentoRepository cannot be null");
        log.info("#{}", instanceId);
    }

    /**
     * Removes line breaks from values that come from the request, to avoid CRLF injection in logs.
     */
    private static String sanitizarLog(String valor) {
        return valor == null ? null : valor.replace("\r", "_").replace("\n", "_");
    }

    /**
     * Registra um novo lançamento financeiro utilizando a estratégia otimizada Insert-First.
     * <p>
     * 1. Valida as regras de negócio antes de montar o documento {@link Lancamento}.<br>
     * 2. Tenta inserir diretamente o documento no Cosmos DB em 1 única chamada de rede (&lt; 10ms).<br>
     * 3. Caso o Cosmos DB retorne conflito (HTTP 409), levanta um IdempotenciaConflitoException.
     * </p>
     *
     * @param request        Dados da requisição contendo comerciante, tipo, valor, moeda e descrição.
     * @param idempotencyKey Chave única de idempotência fornecida no cabeçalho HTTP.
     * @return {@link LancamentoResponse} contendo o DTO de resposta.
     */
    @SuppressFBWarnings(value = "CRLF_INJECTION_LOGS",
            justification = "sanitizarLog removes CR and LF from the logged values.")
    public LancamentoResponse registrarLancamento(
            LancamentoRequest request,
            String idempotencyKey
    ) {
        log.info("Lançamento - ComercianteId: {}, Tipo: {}, Valor: {}, IdempotencyKey: {}",
                sanitizarLog(request.comercianteId()), request.tipoLancamento(), request.valor(),
                sanitizarLog(idempotencyKey));

        Instant agora = Instant.now();

        // 1. Validação de regras de negócio
        validar(idempotencyKey, request);

        // 2. Mapeamento para documento de infraestrutura NoSQL (sem campo TTL no domínio)
        Lancamento document = new Lancamento(
                idempotencyKey.trim(),
                request.comercianteId().trim(),
                request.tipoLancamento(),
                request.valor(),
                request.moeda(),
                request.descricao() != null ? request.descricao().trim() : "",
                agora
        );

        try {
            // 3. Estratégia Insert-First: Tenta gravar diretamente sem leitura prévia
            Lancamento salvo = lancamentoRepository.save(document);
            return mapToResponse(salvo);

        } catch (CosmosException e) {
            if(e.getStatusCode() == HTTP_CONFLICT) {
                throw new IdempotenciaConflitoException("Conflito de chave de idempotência detectado no Cosmos DB.");
            }
            throw e;
        }
    }

    /**
     * Consulta o extrato operacional recente dos lançamentos mantidos no Hot Tier (últimos 365 dias).
     *
     * @param comercianteId ID do comerciante (Partition Key).
     * @param dataInicio    Data civil inicial da busca.
     * @param dataFim       Data civil final da busca.
     * @param pagina        Número da página desejada (1-indexed).
     * @param tamanhoPagina Quantidade de registros por página.
     * @return {@link ExtratoResponse} contendo os itens paginados e metadados de paginação.
     */
    @SuppressFBWarnings(value = "CRLF_INJECTION_LOGS",
            justification = "sanitizarLog removes CR and LF from the logged value.")
    public ExtratoResponse consultarExtrato(
            String comercianteId,
            LocalDate dataInicio,
            LocalDate dataFim,
            int pagina,
            int tamanhoPagina
    ) {
        log.info("Consultando extrato operacional. ComercianteId: {}, Período: {} a {}, Página: {}",
                sanitizarLog(comercianteId), dataInicio, dataFim, pagina);

        Instant inicioInstant = dataInicio.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant fimInstant = dataFim.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);

        PageRequest pageable = PageRequest.of(pagina - 1, tamanhoPagina);

        Page<Lancamento> pageResult = lancamentoRepository.findByComercianteIdAndDataHoraLancamentoBetween(
                comercianteId, inicioInstant, fimInstant, pageable);

        List<LancamentoResponse> itens = pageResult.getContent().stream()
                .map(this::mapToResponse)
                .toList();

        return new ExtratoResponse(
                pagina,
                tamanhoPagina,
                pageResult.getTotalPages(),
                pageResult.getTotalElements(),
                itens
        );
    }

    /**
     * Valida as regras de negócio do lançamento antes da gravação.
     *
     * @param idempotencyKey Chave de idempotência recebida no cabeçalho HTTP.
     * @param request        Dados da requisição.
     */
    private void validar(String idempotencyKey, LancamentoRequest request) {
        //TODO: remove the validation below, it's already done via Jakarta Validation.

        if(idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new RegraNegocioException("A chave de idempotência (id) é obrigatória para o lançamento.");
        }
        if(request.comercianteId() == null || request.comercianteId().isBlank()) {
            throw new RegraNegocioException("O ID do comerciante é obrigatório para o lançamento.");
        }
        if(request.tipoLancamento() == null) {
            throw new RegraNegocioException("O tipo de lançamento (CREDITO ou DEBITO) é obrigatório.");
        }
        if(request.valor() == null || request.valor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException("O valor do lançamento deve ser maior que zero.");
        }
        if(request.moeda() == null) {
            throw new RegraNegocioException("A moeda da transação é obrigatória.");
        }
    }

    private LancamentoResponse mapToResponse(Lancamento doc) {
        return new LancamentoResponse(
                doc.getId(),
                doc.getComercianteId(),
                doc.getId(),
                doc.getTipoLancamento(),
                doc.getValor(),
                doc.getMoeda(),
                doc.getDescricao(),
                doc.getDataHoraLancamento()
        );
    }
}
