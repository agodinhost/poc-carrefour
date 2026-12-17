package com.gec.carrefour.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.azure.cosmos.CosmosContainer;

import com.gec.commons.domain.Lancamento;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@DisplayName("LancamentoRepository Cosmos SDK contract")
class LancamentoRepositoryTest {

    private Method metodo(String nome) {
        return Arrays.stream(LancamentoRepository.class.getMethods())
                .filter(m -> m.getName().equals(nome))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Method not found: " + nome));
    }

    @Test
    @DisplayName("is a repository bean built from the lazy Lancamentos container")
    void deveSerRepositorioComContainerLazy() {
        Repository repository = LancamentoRepository.class.getAnnotation(Repository.class);
        assertThat(repository).isNotNull();
        assertThat(repository.value()).isEqualTo("lancamentoRepository");

        Constructor<?> constructor = LancamentoRepository.class.getConstructors()[0];
        Parameter parameter = constructor.getParameters()[0];

        assertThat(parameter.getType()).isEqualTo(CosmosContainer.class);
        assertThat(parameter.getAnnotation(Lazy.class)).isNotNull();
    }

    @Test
    @DisplayName("findByIdAndComercianteId filters by id and partition key")
    void deveConsultarPorIdEParticao() {
        Method metodo = metodo("findByIdAndComercianteId");

        assertThat(metodo.getReturnType()).isEqualTo(Optional.class);
        assertThat(LancamentoRepository.SQL_FIND_BY_ID)
                .isEqualTo("SELECT * FROM c WHERE c.id = @id AND c.comercianteId = @comercianteId");

        Class<?>[] types = metodo.getParameterTypes();
        assertThat(types).containsExactly(String.class, String.class);
    }

    @Test
    @DisplayName("findByComercianteIdAndDataHoraLancamentoBetween filters, sorts and paginates")
    void deveConsultarExtratoPaginado() {
        Method metodo = metodo("findByComercianteIdAndDataHoraLancamentoBetween");

        assertThat(metodo.getReturnType()).isEqualTo(Page.class);

        assertThat(LancamentoRepository.SQL_EXTRATO_PERIODO)
                .contains("c.comercianteId = @comercianteId")
                .contains("c.dataHoraLancamento >= @inicio")
                .contains("c.dataHoraLancamento <= @fim")
                .contains("ORDER BY c.dataHoraLancamento DESC");
        assertThat(LancamentoRepository.SQL_TOTAL_PERIODO)
                .contains("SELECT VALUE COUNT(1)")
                .contains("c.dataHoraLancamento >= @inicio");

        Class<?>[] types = metodo.getParameterTypes();
        assertThat(types).containsExactly(String.class, Instant.class, Instant.class, Pageable.class);
    }

    @Test
    @DisplayName("save inserts and returns the same document")
    void deveInserirDocumento() {
        Method metodo = metodo("save");

        assertThat(metodo.getReturnType()).isEqualTo(Lancamento.class);
        assertThat(metodo.getParameterTypes()).containsExactly(Lancamento.class);
    }
}
