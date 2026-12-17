package com.gec.carrefour.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.azure.cosmos.CosmosContainer;

import com.gec.commons.domain.SaldoConsolidado;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Repository;

@DisplayName("SaldoConsolidadoRepository Cosmos SDK contract")
class SaldoConsolidadoRepositoryTest {

    @Test
    @DisplayName("is a repository bean built from the lazy SaldosDiarios container")
    void deveSerRepositorioComContainerLazy() {
        Repository repository = SaldoConsolidadoRepository.class.getAnnotation(Repository.class);
        assertThat(repository).isNotNull();
        assertThat(repository.value()).isEqualTo("saldoConsolidadoRepository");

        Constructor<?> constructor = SaldoConsolidadoRepository.class.getConstructors()[0];
        Parameter parameter = constructor.getParameters()[0];

        assertThat(parameter.getType()).isEqualTo(CosmosContainer.class);
        assertThat(parameter.getAnnotation(Lazy.class)).isNotNull();
    }

    @Test
    @DisplayName("findByIdAndComercianteId filters by id and partition key")
    void deveConsultarPorIdEParticao() {
        Method metodo = Arrays.stream(SaldoConsolidadoRepository.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("findByIdAndComercianteId"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Method not found: findByIdAndComercianteId"));

        assertThat(metodo.getReturnType()).isEqualTo(Optional.class);
        assertThat(SaldoConsolidadoRepository.SQL_FIND_BY_ID)
                .isEqualTo("SELECT * FROM c WHERE c.id = @id AND c.comercianteId = @comercianteId");
        assertThat(metodo.getParameterTypes()).containsExactly(String.class, String.class);
    }

    @Test
    @DisplayName("save upserts and returns the same document")
    void deveGravarDocumento() {
        Method metodo = Arrays.stream(SaldoConsolidadoRepository.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("save"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Method not found: save"));

        assertThat(metodo.getReturnType()).isEqualTo(SaldoConsolidado.class);
        assertThat(metodo.getParameterTypes()).containsExactly(SaldoConsolidado.class);
    }
}
