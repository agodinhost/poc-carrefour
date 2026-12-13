package com.gec.carrefour.repository;

import com.azure.spring.data.cosmos.repository.CosmosRepository;
import com.azure.spring.data.cosmos.repository.Query;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("SaldoConsolidadoRepository Cosmos query contract")
class SaldoConsolidadoRepositoryTest {

    @Test
    @DisplayName("is a Spring Data Cosmos repository bound to SaldoConsolidadoDocument")
    void deveSerCosmosRepositoryDoDocumento() {
        assertThat(CosmosRepository.class).isAssignableFrom(SaldoConsolidadoRepository.class);

        Repository repository = SaldoConsolidadoRepository.class.getAnnotation(Repository.class);
        assertThat(repository).isNotNull();
        assertThat(repository.value()).isEqualTo("saldoConsolidadoRepository");
    }

    @Test
    @DisplayName("findByIdAndComercianteId runs a point read on id and partition key")
    void deveConsultarPorIdEParticao() {
        Method metodo = Arrays.stream(SaldoConsolidadoRepository.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("findByIdAndComercianteId"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Method not found: findByIdAndComercianteId"));

        assertThat(metodo.getReturnType()).isEqualTo(Optional.class);

        Query query = metodo.getAnnotation(Query.class);
        assertThat(query).isNotNull();
        assertThat(query.value())
                .isEqualTo("SELECT * FROM c WHERE c.id = @id AND c.comercianteId = @comercianteId");

        List<String> nomes = Arrays.stream(metodo.getParameters())
                .map(Parameter::getName)
                .toList();
        Map<String, String> binds = Arrays.stream(metodo.getParameters())
                .collect(Collectors.toMap(Parameter::getName, p -> p.getAnnotation(Param.class).value()));

        assertThat(nomes).containsExactly("id", "comercianteId");
        assertThat(binds).containsEntry("id", "id")
                .containsEntry("comercianteId", "comercianteId");
    }
}
