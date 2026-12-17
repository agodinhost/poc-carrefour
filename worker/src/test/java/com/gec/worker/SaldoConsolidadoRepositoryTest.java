package com.gec.worker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.azure.cosmos.CosmosContainer;
import com.azure.cosmos.CosmosException;
import com.azure.cosmos.models.CosmosItemRequestOptions;
import com.azure.cosmos.models.CosmosItemResponse;
import com.azure.cosmos.models.PartitionKey;

import com.gec.commons.domain.Moeda;
import com.gec.commons.domain.SaldoConsolidado;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("worker SaldoConsolidadoRepository tests")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class SaldoConsolidadoRepositoryTest {

    private SaldoConsolidado documento() {
        return new SaldoConsolidado("merchant-1_2026-12-13", "merchant-1", LocalDate.of(2026, 12, 13),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, Moeda.BRL, Instant.now());
    }

    private CosmosException error(int status) {
        CosmosException ex = mock(CosmosException.class);
        when(ex.getStatusCode()).thenReturn(status);
        return ex;
    }

    @Test
    void construtorDeveRejeitarDbNulo() {
        assertThatThrownBy(() -> new SaldoConsolidadoRepository(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void readDeveRetornarDocumentoComEtag() {
        CosmosDb db = mock(CosmosDb.class);
        CosmosContainer container = mock(CosmosContainer.class);
        when(db.saldosContainer()).thenReturn(container);
        SaldoConsolidado doc = documento();
        CosmosItemResponse<SaldoConsolidado> response = mock(CosmosItemResponse.class);
        when(response.getItem()).thenReturn(doc);
        when(response.getETag()).thenReturn("etag-1");
        when(container.readItem(eq("merchant-1_2026-12-13"), any(PartitionKey.class), eq(SaldoConsolidado.class)))
                .thenReturn(response);

        SaldoConsolidadoRepository repository = new SaldoConsolidadoRepository(db);
        Optional<SaldoConsolidadoRepository.Item> result =
                repository.read("merchant-1_2026-12-13", "merchant-1");

        assertThat(result).isPresent();
        assertThat(result.get().document()).isSameAs(doc);
        assertThat(result.get().etag()).isEqualTo("etag-1");
    }

    @Test
    @SuppressWarnings("unchecked")
    void readDeveRetornarVazioQuando404() {
        CosmosDb db = mock(CosmosDb.class);
        CosmosContainer container = mock(CosmosContainer.class);
        when(db.saldosContainer()).thenReturn(container);
        CosmosException ex = error(404);
        when(container.readItem(any(String.class), any(PartitionKey.class), eq(SaldoConsolidado.class)))
                .thenThrow(ex);

        SaldoConsolidadoRepository repository = new SaldoConsolidadoRepository(db);

        assertThat(repository.read("id", "merchant-1")).isEmpty();
    }

    @Test
    @SuppressWarnings("unchecked")
    void readDeveRepassarOutrosErrosDoCosmos() {
        CosmosDb db = mock(CosmosDb.class);
        CosmosContainer container = mock(CosmosContainer.class);
        when(db.saldosContainer()).thenReturn(container);
        CosmosException ex = error(500);
        when(container.readItem(any(String.class), any(PartitionKey.class), eq(SaldoConsolidado.class)))
                .thenThrow(ex);

        SaldoConsolidadoRepository repository = new SaldoConsolidadoRepository(db);

        assertThatThrownBy(() -> repository.read("id", "merchant-1")).isSameAs(ex);
    }

    @Test
    void createDeveChamarCreateItem() {
        CosmosDb db = mock(CosmosDb.class);
        CosmosContainer container = mock(CosmosContainer.class);
        when(db.saldosContainer()).thenReturn(container);
        SaldoConsolidadoRepository repository = new SaldoConsolidadoRepository(db);
        SaldoConsolidado doc = documento();

        repository.create(doc);

        verify(container).createItem(eq(doc), eq(new PartitionKey("merchant-1")),
                any(CosmosItemRequestOptions.class));
    }

    @Test
    void replaceDeveChamarReplaceItemComEtag() {
        CosmosDb db = mock(CosmosDb.class);
        CosmosContainer container = mock(CosmosContainer.class);
        when(db.saldosContainer()).thenReturn(container);
        SaldoConsolidadoRepository repository = new SaldoConsolidadoRepository(db);
        SaldoConsolidado doc = documento();

        repository.replace(doc, "etag-1");
        verify(container).replaceItem(eq(doc), eq("merchant-1_2026-12-13"),
                eq(new PartitionKey("merchant-1")), any(CosmosItemRequestOptions.class));

        repository.replace(doc, "   ");
        verify(container, org.mockito.Mockito.times(2)).replaceItem(eq(doc), eq("merchant-1_2026-12-13"),
                eq(new PartitionKey("merchant-1")), any(CosmosItemRequestOptions.class));
    }
}
