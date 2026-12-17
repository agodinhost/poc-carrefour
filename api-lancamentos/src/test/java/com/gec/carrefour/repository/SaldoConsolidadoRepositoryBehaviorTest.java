package com.gec.carrefour.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosQueryRequestOptions;
import com.azure.cosmos.models.PartitionKey;
import com.azure.cosmos.models.SqlQuerySpec;
import com.azure.cosmos.util.CosmosPagedIterable;

import com.gec.commons.domain.Moeda;
import com.gec.commons.domain.SaldoConsolidado;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("SaldoConsolidadoRepository behavior tests")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class SaldoConsolidadoRepositoryBehaviorTest {

    private SaldoConsolidado documento() {
        return new SaldoConsolidado("merchant-1_2026-12-13", "merchant-1", LocalDate.of(2026, 12, 13),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, Moeda.BRL, Instant.now());
    }

    @SuppressWarnings("unchecked")
    private CosmosPagedIterable<SaldoConsolidado> paged(List<SaldoConsolidado> lista) {
        CosmosPagedIterable<SaldoConsolidado> paged = mock(CosmosPagedIterable.class);
        when(paged.iterator()).thenAnswer(inv -> lista.iterator());
        return paged;
    }

    @Test
    void saveDeveFazerUpsert() {
        CosmosContainer container = mock(CosmosContainer.class);
        SaldoConsolidadoRepository repository = new SaldoConsolidadoRepository(container);
        SaldoConsolidado doc = documento();

        assertThat(repository.save(doc)).isSameAs(doc);
        verify(container).upsertItem(eq(doc), eq(new PartitionKey("merchant-1")), any(CosmosItemRequestOptions.class));
    }

    @Test
    void saveDeveValidarArgumentos() {
        SaldoConsolidadoRepository repository = new SaldoConsolidadoRepository(mock(CosmosContainer.class));

        assertThatThrownBy(() -> repository.save(null)).isInstanceOf(NullPointerException.class);
        SaldoConsolidado semId = documento();
        semId.setId(null);
        assertThatThrownBy(() -> repository.save(semId)).isInstanceOf(NullPointerException.class);
        SaldoConsolidado semComerciante = documento();
        semComerciante.setComercianteId(null);
        assertThatThrownBy(() -> repository.save(semComerciante)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void findDeveRetornarDocumentoOuVazio() {
        CosmosContainer container = mock(CosmosContainer.class);
        SaldoConsolidadoRepository repository = new SaldoConsolidadoRepository(container);
        SaldoConsolidado doc = documento();
        CosmosPagedIterable<SaldoConsolidado> comDoc = paged(List.of(doc));
        CosmosPagedIterable<SaldoConsolidado> vazio = paged(List.of());
        when(container.queryItems(any(SqlQuerySpec.class), any(CosmosQueryRequestOptions.class), eq(SaldoConsolidado.class)))
                .thenReturn(comDoc, vazio);

        Optional<SaldoConsolidado> found = repository.findByIdAndComercianteId("merchant-1_2026-12-13", "merchant-1");
        assertThat(found).contains(doc);
        assertThat(repository.findByIdAndComercianteId("merchant-1_2026-12-13", "merchant-1")).isEmpty();
    }

    @Test
    void findDeveValidarArgumentos() {
        SaldoConsolidadoRepository repository = new SaldoConsolidadoRepository(mock(CosmosContainer.class));

        assertThatThrownBy(() -> repository.findByIdAndComercianteId(null, "m"))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> repository.findByIdAndComercianteId("id", null))
                .isInstanceOf(NullPointerException.class);
    }
}
