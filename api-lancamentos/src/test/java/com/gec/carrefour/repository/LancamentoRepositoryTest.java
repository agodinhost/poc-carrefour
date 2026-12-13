package com.gec.carrefour.repository;

import com.azure.spring.data.cosmos.repository.CosmosRepository;
import com.azure.spring.data.cosmos.repository.Query;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("LancamentoRepository Cosmos query contract")
class LancamentoRepositoryTest {

    private Method metodo(String nome) {
        return Arrays.stream(LancamentoRepository.class.getMethods())
                .filter(m -> m.getName().equals(nome))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Method not found: " + nome));
    }

    private Map<String, String> parametros(Method metodo) {
        return Arrays.stream(metodo.getParameters())
                .filter(p -> p.isAnnotationPresent(Param.class))
                .collect(Collectors.toMap(Parameter::getName,
                        p -> p.getAnnotation(Param.class).value()));
    }

    @Test
    @DisplayName("is a Spring Data Cosmos repository bound to LancamentoDocument")
    void deveSerCosmosRepositoryDoDocumento() {
        assertThat(CosmosRepository.class).isAssignableFrom(LancamentoRepository.class);

        Repository repository = LancamentoRepository.class.getAnnotation(Repository.class);
        assertThat(repository).isNotNull();
        assertThat(repository.value()).isEqualTo("lancamentoRepository");
    }

    @Test
    @DisplayName("findByIdAndComercianteId filters by id and partition key")
    void deveConsultarPorIdEParticao() {
        Method metodo = metodo("findByIdAndComercianteId");

        assertThat(metodo.getReturnType()).isEqualTo(Optional.class);
        assertThat(metodo.getAnnotation(Query.class).value())
                .isEqualTo("SELECT * FROM c WHERE c.id = @id AND c.comercianteId = @comercianteId");

        Map<String, String> params = parametros(metodo);
        assertThat(params).containsEntry("id", "id")
                .containsEntry("comercianteId", "comercianteId");
    }

    @Test
    @DisplayName("findByComercianteIdAndDataHoraLancamentoBetween filters, sorts and paginates")
    void deveConsultarExtratoPaginado() {
        Method metodo = metodo("findByComercianteIdAndDataHoraLancamentoBetween");

        assertThat(metodo.getReturnType()).isEqualTo(Page.class);

        String query = metodo.getAnnotation(Query.class).value();
        assertThat(query)
                .contains("c.comercianteId = @comercianteId")
                .contains("c.dataHoraLancamento >= @inicio")
                .contains("c.dataHoraLancamento <= @fim")
                .contains("ORDER BY c.dataHoraLancamento DESC");

        Map<String, String> params = parametros(metodo);
        assertThat(params).containsEntry("comercianteId", "comercianteId")
                .containsEntry("inicio", "inicio")
                .containsEntry("fim", "fim");

        Class<?>[] types = metodo.getParameterTypes();
        assertThat(types).contains(Instant.class, Pageable.class);
    }
}
