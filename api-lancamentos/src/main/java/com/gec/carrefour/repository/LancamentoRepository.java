package com.gec.carrefour.repository;

import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlParameter;
import com.azure.cosmos.models.SqlQuerySpec;
import com.gec.commons.domain.Lancamento;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

/**
 * Repositório do container 'Lancamentos' no Azure Cosmos DB (Hot Tier / Write Side).
 * <p>
 * Usa o SDK Java do Cosmos DB direto no {@link CosmosContainer}, sem Spring Data. As consultas são
 * SQL do Cosmos DB (SELECT) e as gravações são chamadas do SDK (createItem).
 * </p>
 * <ul>
 *   <li>{@link #save(Lancamento)} insere o documento. Uma Idempotency-Key repetida gera
 *       {@link com.azure.cosmos.CosmosException} com status HTTP 409.</li>
 *   <li>{@link #findByIdAndComercianteId(String, String)} é a busca de recuperação do fallback idempotente.</li>
 *   <li>{@link #findByComercianteIdAndDataHoraLancamentoBetween} consulta o extrato paginado do Hot Tier.</li>
 * </ul>
 */
@Repository("lancamentoRepository")
public class LancamentoRepository {

    /**
     * Busca de um lançamento pela chave primária e pela chave de partição.
     */
    static final String SQL_FIND_BY_ID =
            "SELECT * FROM c WHERE c.id = @id AND c.comercianteId = @comercianteId";

    /**
     * Consulta do extrato do período, ordenada da data mais recente para a mais antiga.
     * A paginação é acrescentada em tempo de execução (OFFSET / LIMIT).
     */
    static final String SQL_EXTRATO_PERIODO =
            "SELECT * FROM c WHERE c.comercianteId = @comercianteId" +
                    " AND c.dataHoraLancamento >= @inicio" +
                    " AND c.dataHoraLancamento <= @fim" +
                    " ORDER BY c.dataHoraLancamento DESC";

    /**
     * Total de registros do período, sem trazer os documentos.
     */
    static final String SQL_TOTAL_PERIODO =
            "SELECT VALUE COUNT(1) FROM c WHERE c.comercianteId = @comercianteId" +
                    " AND c.dataHoraLancamento >= @inicio" +
                    " AND c.dataHoraLancamento <= @fim";

    /**
     * Formato de data igual ao gravado no documento. O Cosmos DB compara as datas como texto.
     */
    private static final DateTimeFormatter SQL_INSTANT = DateTimeFormatter
            .ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
            .withZone(ZoneOffset.UTC);

    private final CosmosContainer container;

    /**
     * <p>DI Constructor.</p>
     * <p>@Lazy mantém a criação do cliente e da conexão fora do startup do Spring Boot.</p>
     */
    public LancamentoRepository(
            @Lazy @Qualifier("lancamentos") CosmosContainer container
    ) {
        this.container = Objects.requireNonNull(container, "container cannot be null");
    }

    /**
     * Insere um novo lançamento no container.
     * <p>
     * Não faz upsert: a chave de idempotência repetida gera conflito (HTTP 409), que o serviço trata
     * como re-submissão.
     * </p>
     *
     * @param document Documento a inserir.
     * @return O mesmo documento recebido.
     */
    public Lancamento save(
            Lancamento document
    ) {
        Objects.requireNonNull(document, "document cannot be null");
        Objects.requireNonNull(document.getId(), "document.id cannot be null");
        final var partitionKey = new PartitionKey(
                Objects.requireNonNull(document.getComercianteId(), "document.comercianteId cannot be null"));

        container.createItem(document, partitionKey, new CosmosItemRequestOptions());
        return document;
    }

    /**
     * Busca um lançamento por ID (Idempotency-Key) e chave de partição (comercianteId).
     * <p>
     * Utilizado no fallback da estratégia Insert-First, quando o insert retorna conflito HTTP 409.
     * </p>
     *
     * @param id            Chave de idempotência da transação.
     * @param comercianteId Identificador do comerciante (Partition Key).
     * @return Optional contendo o documento de lançamento se existente.
     */
    public Optional<Lancamento> findByIdAndComercianteId(
            String id,
            String comercianteId
    ) {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(comercianteId, "comercianteId cannot be null");

        final var spec = new SqlQuerySpec(SQL_FIND_BY_ID, List.of(
                new SqlParameter("@id", id),
                new SqlParameter("@comercianteId", comercianteId)
        ));
        final var options = new CosmosQueryRequestOptions().setPartitionKey(new PartitionKey(comercianteId));

        final var iterator = container.queryItems(spec, options, Lancamento.class).iterator();
        return iterator.hasNext() ? Optional.of(iterator.next()) : Optional.empty();
    }

    /**
     * Consulta paginada do extrato operacional de lançamentos mantidos no Hot Tier.
     *
     * @param comercianteId Identificador do comerciante (Partition Key).
     * @param inicio        Timestamp UTC inicial do período.
     * @param fim           Timestamp UTC final do período.
     * @param pageable      Configuração de paginação Spring Data.
     * @return Página contendo a lista de documentos de lançamento.
     */
    public Page<Lancamento> findByComercianteIdAndDataHoraLancamentoBetween(
            String comercianteId,
            Instant inicio,
            Instant fim,
            Pageable pageable
    ) {
        Objects.requireNonNull(comercianteId, "comercianteId cannot be null");
        Objects.requireNonNull(inicio, "inicio cannot be null");
        Objects.requireNonNull(fim, "fim cannot be null");
        Objects.requireNonNull(pageable, "pageable cannot be null");

        final long offset = pageable.getOffset();
        final int limit = pageable.getPageSize();
        if (offset < 0 || limit <= 0) {
            throw new IllegalArgumentException("Pageable inválido: offset=" + offset + ", limit=" + limit);
        }

        final var parameters = List.of(
                new SqlParameter("@comercianteId", comercianteId),
                new SqlParameter("@inicio", SQL_INSTANT.format(inicio)),
                new SqlParameter("@fim", SQL_INSTANT.format(fim))
        );
        final var options = new CosmosQueryRequestOptions().setPartitionKey(new PartitionKey(comercianteId));

        final var pageSpec = new SqlQuerySpec(
                SQL_EXTRATO_PERIODO + " OFFSET " + offset + " LIMIT " + limit,
                parameters
        );

        final var conteudo = new java.util.ArrayList<Lancamento>();
        for (Lancamento document : container.queryItems(pageSpec, options, Lancamento.class)) {
            conteudo.add(document);
        }

        final long total = contar(parameters, options);

        return new PageImpl<>(
                conteudo,
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()),
                total
        );
    }

    private long contar(
            List<SqlParameter> parameters,
            CosmosQueryRequestOptions options
    ) {
        final var countSpec = new SqlQuerySpec(SQL_TOTAL_PERIODO, parameters);
        final var iterator = container.queryItems(countSpec, options, Long.class).iterator();
        if (!iterator.hasNext()) {
            return 0L;
        }
        final Long total = iterator.next();
        return total != null ? total : 0L;
    }
}
