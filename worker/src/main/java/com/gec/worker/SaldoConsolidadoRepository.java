package com.gec.worker;

import com.gec.commons.domain.SaldoConsolidado;

import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.PartitionKey;

import java.util.Objects;
import java.util.Optional;

/**
 * <p>Reads and writes the daily consolidated balance in the 'SaldosDiarios' container.
 * <p>The document key is deterministic: '{comercianteId}_{dataConsolidacao}', and the partition
 * key is '/comercianteId'. A read by key and partition is a single-partition point read.
 */
final class SaldoConsolidadoRepository {

    private static final int HTTP_NOT_FOUND = 404;

    /**
     * Document and its ETag, used to replace the document only if nobody changed it in between.
     */
    record Item(SaldoConsolidado document, String etag) {
    }

    private final CosmosDb db;

    SaldoConsolidadoRepository(CosmosDb db) {
        this.db = Objects.requireNonNull(db, "db cannot be null");
    }

    /**
     * Reads one balance document.
     *
     * @param id            deterministic key '{comercianteId}_{dataConsolidacao}'.
     * @param comercianteId partition key.
     * @return the document with its ETag, or empty when the document does not exist.
     */
    Optional<Item> read(String id, String comercianteId) {
        try {
            final var response = db.saldosContainer()
                    .readItem(id, new PartitionKey(comercianteId), SaldoConsolidado.class);
            return Optional.of(new Item(response.getItem(), response.getETag()));
        } catch (CosmosException e) {
            if (e.getStatusCode() == HTTP_NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        }
    }

    /**
     * Creates a new balance document.
     *
     * @param document document to create.
     */
    void create(SaldoConsolidado document) {
        db.saldosContainer().createItem(
                document,
                new PartitionKey(document.getComercianteId()),
                new CosmosItemRequestOptions()
        );
    }

    /**
     * Replaces an existing balance document, only if the ETag still matches.
     *
     * @param document document to write.
     * @param etag     ETag read with the document.
     */
    void replace(SaldoConsolidado document, String etag) {
        final var options = new CosmosItemRequestOptions();
        if (etag != null && !etag.isBlank()) {
            options.setIfMatchETag(etag);
        }
        db.saldosContainer().replaceItem(
                document,
                document.getId(),
                new PartitionKey(document.getComercianteId()),
                options
        );
    }
}
