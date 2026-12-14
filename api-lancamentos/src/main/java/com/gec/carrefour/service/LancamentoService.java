package com.gec.carrefour.service;

import com.azure.cosmos.CosmosException;
import com.gec.carrefour.dtos.ExtratoResponse;
import com.gec.carrefour.dtos.LancamentoRequest;
import com.gec.carrefour.dtos.LancamentoResponse;
import com.gec.carrefour.dtos.RegistroLancamentoResult;
import com.gec.carrefour.exceptions.RecursoNaoEncontradoException;
import com.gec.carrefour.domain.Lancamento;
import com.gec.carrefour.repository.LancamentoRepository;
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

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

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
     * Registra um novo lançamento financeiro utilizando a estratégia otimizada Insert-First.
     * <p>
     * 1. Valida as regras de negócio antes de montar o documento {@link Lancamento}.<br>
     * 2. Tenta inserir diretamente o documento no Cosmos DB em 1 única chamada de rede (&lt; 10ms).<br>
     * 3. Caso o Cosmos DB retorne conflito (HTTP 409), recupera o lançamento original para garantir a resposta idempotente (HTTP 200 OK).
     * </p>
     *
     * @param request        Dados da requisição contendo comerciante, tipo, valor, moeda e descrição.
     * @param idempotencyKey Chave única de idempotência fornecida no cabeçalho HTTP.
     * @return {@link RegistroLancamentoResult} contendo o DTO de resposta e o indicador se é uma nova transação.
     */
    public RegistroLancamentoResult registrarLancamento(
            LancamentoRequest request,
            String idempotencyKey
    ) {
        log.info("Processando registro de lançamento via Insert-First. ComercianteId: {}, Tipo: {}, Valor: {}, IdempotencyKey: {}",
                request.comercianteId(), request.tipoLancamento(), request.valor(), idempotencyKey);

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
            log.info("Lançamento inserido com sucesso (Nova Transação). IdempotencyKey: {}", idempotencyKey);
            return new RegistroLancamentoResult(mapToResponse(salvo), true); // Nova Transação (HTTP 201)

        } catch (CosmosException e) {
            if (e.getStatusCode() == 409) {
                // Fallback para Re-submissão Idempotente: Chave primária duplicada no Cosmos DB
                log.warn("Conflito de chave de idempotência detectado no Cosmos DB (HTTP 409). Recuperando registro existente para IdempotencyKey: {}", idempotencyKey);

                Lancamento existente = lancamentoRepository.findByIdAndComercianteId(idempotencyKey, request.comercianteId())
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Lançamento com a chave de idempotência '{}' não foi encontrado após conflito 409.", idempotencyKey));

                return new RegistroLancamentoResult(mapToResponse(existente), false); // Re-submissão (HTTP 200)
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
    public ExtratoResponse consultarExtrato(
            String comercianteId,
            LocalDate dataInicio,
            LocalDate dataFim,
            int pagina,
            int tamanhoPagina
    ) {
        log.info("Consultando extrato operacional. ComercianteId: {}, Período: {} a {}, Página: {}",
                comercianteId, dataInicio, dataFim, pagina);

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
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("A chave de idempotência (id) é obrigatória para o lançamento.");
        }
        if (request.comercianteId() == null || request.comercianteId().isBlank()) {
            throw new IllegalArgumentException("O ID do comerciante é obrigatório para o lançamento.");
        }
        if (request.tipoLancamento() == null) {
            throw new IllegalArgumentException("O tipo de lançamento (CREDITO ou DEBITO) é obrigatório.");
        }
        if (request.valor() == null || request.valor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O valor do lançamento deve ser maior que zero.");
        }
        if (request.moeda() == null) {
            throw new IllegalArgumentException("A moeda da transação é obrigatória.");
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
