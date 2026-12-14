package com.gec.carrefour.repository;

import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlParameter;
import com.azure.cosmos.models.SqlQuerySpec;
import com.gec.carrefour.domain.SaldoConsolidado;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Repositório do container 'SaldosDiarios' no Azure Cosmos DB (Read Side / Financial Accounting).
 * <p>
 * Usa o SDK Java do Cosmos DB direto no {@link CosmosContainer}, sem Spring Data. A busca usa o ID
 * determinístico '{comercianteId}_{dataConsolidacao}' com a chave de partição e a gravação usa upsert.
 * </p>
 */
@Repository("saldoConsolidadoRepository")
public class SaldoConsolidadoRepository {

    /**
     * Busca do saldo pela chave primária determinística e pela chave de partição.
     */
    static final String SQL_FIND_BY_ID =
            "SELECT * FROM c WHERE c.id = @id AND c.comercianteId = @comercianteId";

    private final CosmosContainer container;

    /**
     * <p>DI Constructor.</p>
     * <p>@Lazy mantém a criação do cliente e da conexão fora do startup do Spring Boot.</p>
     */
    public SaldoConsolidadoRepository(
            @Lazy @Qualifier("saldosDiarios") CosmosContainer container
    ) {
        this.container = Objects.requireNonNull(container, "container cannot be null");
    }

    /**
     * Grava o saldo consolidado. Usa upsert: cria o documento ou substitui o documento da mesma
     * chave (id + comercianteId).
     *
     * @param document Documento a gravar.
     * @return O mesmo documento recebido.
     */
    public SaldoConsolidado save(SaldoConsolidado document) {
        Objects.requireNonNull(document, "document cannot be null");
        Objects.requireNonNull(document.getId(), "document.id cannot be null");
        final var partitionKey = new PartitionKey(
                Objects.requireNonNull(document.getComercianteId(), "document.comercianteId cannot be null"));

        container.upsertItem(document, partitionKey, new CosmosItemRequestOptions());
        return document;
    }

    /**
     * Busca o saldo consolidado diário por ID determinístico e chave de partição.
     * <p>
     * Uma única partição lógica é lida, com custo baixo de RU, o que atende picos de 50 req/s.
     * </p>
     *
     * @param id            Chave determinística no formato '{comercianteId}_{dataConsolidacao}'.
     * @param comercianteId Identificador do comerciante (Partition Key).
     * @return Optional contendo o documento do saldo consolidado diário se existente.
     */
    public Optional<SaldoConsolidado> findByIdAndComercianteId(String id, String comercianteId) {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(comercianteId, "comercianteId cannot be null");

        final var spec = new SqlQuerySpec(SQL_FIND_BY_ID, List.of(
                new SqlParameter("@id", id),
                new SqlParameter("@comercianteId", comercianteId)
        ));
        final var options = new CosmosQueryRequestOptions().setPartitionKey(new PartitionKey(comercianteId));

        for (SaldoConsolidado document : container.queryItems(spec, options, SaldoConsolidado.class)) {
            return Optional.of(document);
        }
        return Optional.empty();
    }
}
