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

import com.gec.commons.domain.Lancamento;
import com.gec.commons.domain.Moeda;
import com.gec.commons.domain.TipoLancamento;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@DisplayName("LancamentoRepository behavior tests")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class LancamentoRepositoryBehaviorTest {

    private static final Instant DATA = Instant.parse("2026-12-13T10:15:30Z");

    private Lancamento documento() {
        return new Lancamento("idem-1", "merchant-1", TipoLancamento.CREDITO,
                new BigDecimal("10.00"), Moeda.BRL, "venda", DATA);
    }

    @SuppressWarnings("unchecked")
    private CosmosPagedIterable<Lancamento> pagedLancamentos(List<Lancamento> lista) {
        CosmosPagedIterable<Lancamento> paged = mock(CosmosPagedIterable.class);
        when(paged.iterator()).thenAnswer(inv -> lista.iterator());
        return paged;
    }

    @SuppressWarnings("unchecked")
    private CosmosPagedIterable<Long> pagedLongs(List<Long> lista) {
        CosmosPagedIterable<Long> paged = mock(CosmosPagedIterable.class);
        when(paged.iterator()).thenAnswer(inv -> lista.iterator());
        return paged;
    }

    @Test
    void saveDeveInserirNoContainer() {
        CosmosContainer container = mock(CosmosContainer.class);
        LancamentoRepository repository = new LancamentoRepository(container);
        Lancamento doc = documento();

        Lancamento saved = repository.save(doc);

        assertThat(saved).isSameAs(doc);
        verify(container).createItem(eq(doc), eq(new PartitionKey("merchant-1")), any(CosmosItemRequestOptions.class));
    }

    @Test
    void saveDeveValidarArgumentos() {
        CosmosContainer container = mock(CosmosContainer.class);
        LancamentoRepository repository = new LancamentoRepository(container);

        assertThatThrownBy(() -> repository.save(null)).isInstanceOf(NullPointerException.class);
        Lancamento semId = documento();
        semId.setId(null);
        assertThatThrownBy(() -> repository.save(semId)).isInstanceOf(NullPointerException.class);
        Lancamento semComerciante = documento();
        semComerciante.setComercianteId(null);
        assertThatThrownBy(() -> repository.save(semComerciante)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void findByIdDeveRetornarDocumentoOuVazio() {
        CosmosContainer container = mock(CosmosContainer.class);
        LancamentoRepository repository = new LancamentoRepository(container);
        Lancamento doc = documento();
        CosmosPagedIterable<Lancamento> comDoc = pagedLancamentos(List.of(doc));
        CosmosPagedIterable<Lancamento> vazio = pagedLancamentos(List.of());
        when(container.queryItems(any(SqlQuerySpec.class), any(CosmosQueryRequestOptions.class), eq(Lancamento.class)))
                .thenReturn(comDoc, vazio);

        Optional<Lancamento> found = repository.findByIdAndComercianteId("idem-1", "merchant-1");
        assertThat(found).contains(doc);
        assertThat(repository.findByIdAndComercianteId("idem-1", "merchant-1")).isEmpty();
    }

    @Test
    void findByIdDeveValidarArgumentos() {
        LancamentoRepository repository = new LancamentoRepository(mock(CosmosContainer.class));
        assertThatThrownBy(() -> repository.findByIdAndComercianteId(null, "m"))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> repository.findByIdAndComercianteId("id", null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void findByPeriodoDevePaginarEContarTotal() {
        CosmosContainer container = mock(CosmosContainer.class);
        LancamentoRepository repository = new LancamentoRepository(container);
        Lancamento doc = documento();
        CosmosPagedIterable<Lancamento> docs = pagedLancamentos(List.of(doc));
        CosmosPagedIterable<Long> total = pagedLongs(List.of(1L));
        when(container.queryItems(any(SqlQuerySpec.class), any(CosmosQueryRequestOptions.class), eq(Lancamento.class)))
                .thenReturn(docs);
        when(container.queryItems(any(SqlQuerySpec.class), any(CosmosQueryRequestOptions.class), eq(Long.class)))
                .thenReturn(total);

        Page<Lancamento> page = repository.findByComercianteIdAndDataHoraLancamentoBetween(
                "merchant-1", DATA, DATA.plusSeconds(60), PageRequest.of(0, 20));

        assertThat(page.getContent()).containsExactly(doc);
        assertThat(page.getTotalElements()).isEqualTo(1L);
        assertThat(page.getTotalPages()).isEqualTo(1);
    }

    @Test
    void findByPeriodoDeveRetornarZeroQuandoNaoHaTotal() {
        CosmosContainer container = mock(CosmosContainer.class);
        LancamentoRepository repository = new LancamentoRepository(container);
        CosmosPagedIterable<Lancamento> vazio = pagedLancamentos(List.of());
        CosmosPagedIterable<Long> semTotal = pagedLongs(Collections.emptyList());
        CosmosPagedIterable<Long> totalNulo = pagedLongs(Collections.singletonList(null));
        when(container.queryItems(any(SqlQuerySpec.class), any(CosmosQueryRequestOptions.class), eq(Lancamento.class)))
                .thenReturn(vazio);
        when(container.queryItems(any(SqlQuerySpec.class), any(CosmosQueryRequestOptions.class), eq(Long.class)))
                .thenReturn(semTotal, totalNulo);

        Page<Lancamento> page = repository.findByComercianteIdAndDataHoraLancamentoBetween(
                "merchant-1", DATA, DATA.plusSeconds(60), PageRequest.of(0, 20));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();

        page = repository.findByComercianteIdAndDataHoraLancamentoBetween(
                "merchant-1", DATA, DATA.plusSeconds(60), PageRequest.of(0, 20));
        assertThat(page.getTotalElements()).isZero();
    }

    @Test
    void findByPeriodoDeveValidarArgumentosEPageable() {
        LancamentoRepository repository = new LancamentoRepository(mock(CosmosContainer.class));
        Instant inicio = DATA;
        Instant fim = DATA.plusSeconds(60);
        Pageable pageable = PageRequest.of(0, 20);

        assertThatThrownBy(() -> repository.findByComercianteIdAndDataHoraLancamentoBetween(
                null, inicio, fim, pageable)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> repository.findByComercianteIdAndDataHoraLancamentoBetween(
                "m", null, fim, pageable)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> repository.findByComercianteIdAndDataHoraLancamentoBetween(
                "m", inicio, null, pageable)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> repository.findByComercianteIdAndDataHoraLancamentoBetween(
                "m", inicio, fim, null)).isInstanceOf(NullPointerException.class);

        Pageable negativo = mock(Pageable.class);
        when(negativo.getOffset()).thenReturn(-1L);
        when(negativo.getPageSize()).thenReturn(20);
        assertThatThrownBy(() -> repository.findByComercianteIdAndDataHoraLancamentoBetween(
                "m", inicio, fim, negativo)).isInstanceOf(IllegalArgumentException.class);

        Pageable limiteZero = mock(Pageable.class);
        when(limiteZero.getOffset()).thenReturn(0L);
        when(limiteZero.getPageSize()).thenReturn(0);
        assertThatThrownBy(() -> repository.findByComercianteIdAndDataHoraLancamentoBetween(
                "m", inicio, fim, limiteZero)).isInstanceOf(IllegalArgumentException.class);
    }
}
