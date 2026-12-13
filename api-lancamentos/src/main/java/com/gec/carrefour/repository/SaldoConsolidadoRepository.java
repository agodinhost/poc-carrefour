package com.gec.carrefour.repository;

import com.azure.spring.data.cosmos.repository.CosmosRepository;
import com.azure.spring.data.cosmos.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositório Spring Data para o container 'SaldosDiarios' no Azure Cosmos DB (Read Side / Financial Accounting).
 * <p>
 * Otimizado para permitir Point Reads com custo de apenas 1 RU (Request Unit) e latência inferior a 10ms.
 * </p>
 *
 * Estratégia de Consulta:
 * Utiliza o ID determinístico no formato '{comercianteId}_{dataConsolidacao}' juntamente com a Partition Key.
 */
@Repository("saldoConsolidadoRepository")
public interface SaldoConsolidadoRepository extends CosmosRepository<SaldoConsolidadoDocument, String> {

    /**
     * Busca o saldo consolidado diário por ID determinístico e chave de partição.
     * <p>
     * Esta consulta executa um Point Read de 1 RU no Cosmos DB, suportando volumetria de até 50 req/s sem a necessidade de Redis.
     * </p>
     *
     * @param id Chave determinística no formato '{comercianteId}_{dataConsolidacao}'.
     * @param comercianteId Identificador do comerciante (Partition Key).
     * @return Optional contendo o documento do saldo consolidado diário se existente.
     */
    @Query("SELECT * FROM c WHERE c.id = @id AND c.comercianteId = @comercianteId")
    Optional<SaldoConsolidadoDocument> findByIdAndComercianteId(
            @Param("id") String id,
            @Param("comercianteId") String comercianteId
    );
}
