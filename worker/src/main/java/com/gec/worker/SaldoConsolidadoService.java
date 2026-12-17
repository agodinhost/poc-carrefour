package com.gec.worker;

import com.gec.commons.XObjMapper;
import com.gec.commons.domain.Lancamento;
import com.gec.commons.domain.Moeda;
import com.gec.commons.domain.SaldoConsolidado;

import com.azure.cosmos.CosmosException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * <p>Applies one change-feed event to the daily consolidated balance.
 * <p><p>Rule:
 *     <ol>tipoLancamento = CREDITO: totalCreditos = totalCreditos + valor.</ol>
 *     <ol>tipoLancamento = DEBITO: totalDebitos = totalDebitos + valor.</ol>
 *     <ol>saldoFinal = totalCreditos - totalDebitos.</ol>
 * <p>The document is read, changed and written back in the 'SaldosDiarios' container. The replace
 * uses the ETag of the read, so two workers that handle events of the same merchant and day do not
 * lose an update: the loser of the race reads the document again and adds its value to the new
 * version.
 */
final class SaldoConsolidadoService {

    /**
     * Number of read-modify-write rounds when another writer changed the document first.
     */
    static final int MAX_ATTEMPTS = 5;

    private final Logger log;
    private final SaldoConsolidadoRepository repository;

    SaldoConsolidadoService(Logger log, SaldoConsolidadoRepository repository) {
        this.log = Objects.requireNonNull(log, "log cannot be null");
        this.repository = Objects.requireNonNull(repository, "repository cannot be null");
    }

    /**
     * Builds the service with the shared Cosmos DB client.
     *
     * @param log logger of the current invocation.
     * @return the service.
     */
    static SaldoConsolidadoService create(Logger log) {
        return new SaldoConsolidadoService(log, new SaldoConsolidadoRepository(CosmosDb.get()));
    }

    /**
     * Adds one lançamento to the daily balance of its merchant.
     *
     * @param item lançamento received from the change-feed.
     * @return the balance document after the update.
     */
    SaldoConsolidado atualizar(Lancamento item) {
        Objects.requireNonNull(item, "item cannot be null");
        if(item.getId() == null || item.getId().isBlank()) {
            throw new IllegalArgumentException("event without id");
        }
        if(item.getComercianteId() == null || item.getComercianteId().isBlank()) {
            throw new IllegalArgumentException("event without comercianteId");
        }
        if(item.getValor() == null || item.getValor().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("event from id=" + item.getId() + " without a positive valor");
        }

        /* The balance is per civil day of the lançamento, in UTC. */
        final var dataHora = item.getDataHoraLancamento() != null ? item.getDataHoraLancamento() : Instant.now();
        final var data = LocalDate.ofInstant(dataHora, ZoneOffset.UTC);
        final var comercianteId = item.getComercianteId().trim();
        final var id = SaldoConsolidado.gerarIdDocumento(comercianteId, data);
        final var moeda = item.getMoeda() != null ? item.getMoeda() : Moeda.BRL;

        CosmosException lastFailure = null;
        for(var attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            final var current = repository.read(id, comercianteId);
            final var document = current
                    .map(SaldoConsolidadoRepository.Item::document)
                    .orElseGet(() -> new SaldoConsolidado(
                            id, comercianteId, data,
                            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                            moeda, Instant.now()));

            document.acumularOperacao(item.getTipoLancamento(), item.getValor());
            /* Keep the invariant: saldoFinal is always the difference of the two totals. */
            document.setSaldoFinal(valorOuZero(document.getTotalCreditos())
                    .subtract(valorOuZero(document.getTotalDebitos())));

            try {
                if(current.isPresent()) {
                    repository.replace(document, current.get().etag());
                } else {
                    repository.create(document);
                }
                return document;
            } catch (CosmosException e) {
                /* 409: another worker created the document; 412: another worker replaced it. */
                if(e.getStatusCode() != 409 && e.getStatusCode() != 412) {
                    throw e;
                }
                lastFailure = e;
                log.warning("saldo " + id + " changed by another worker (status " + e.getStatusCode() +
                        "), attempt " + attempt + "/" + MAX_ATTEMPTS + ".");
            }
        }

        throw new IllegalStateException("could not update the saldo " + id +
                " after " + MAX_ATTEMPTS + " attempts.", lastFailure);
    }

    /**
     * Turns the JSON body of the event into a {@link Lancamento}.
     *
     * @param message body of the Service Bus message.
     * @return the lançamento.
     * @throws java.io.IOException when the body is not valid JSON for the model.
     */
    static Lancamento parse(String message) throws java.io.IOException {
        return XObjMapper.createObjectMapper().readValue(message, Lancamento.class);
    }

    private static BigDecimal valorOuZero(BigDecimal valor) {
        return valor != null ? valor : BigDecimal.ZERO;
    }
}
