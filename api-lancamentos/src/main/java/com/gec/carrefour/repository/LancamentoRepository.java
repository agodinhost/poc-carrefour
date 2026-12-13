package com.gec.carrefour.repository;

import com.azure.spring.data.cosmos.repository.CosmosRepository;
import com.azure.spring.data.cosmos.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

/**
 * Repositório Spring Data para o container 'Lancamentos' no Azure Cosmos DB (Hot Tier / Write Side).
 * <p>
 * Esta interface estende CosmosRepository e utiliza anotações @Query com @Param explícitos para garantir
 * execução determinística e prevenir falhas de resolução de métodos pelo SDK.
 * </p>
 *
 * Funcionalidades principais:
 * <ul>
 *   <li>Suporte à busca de recuperação para a estratégia Insert-First (em caso de HTTP 409 Conflict).</li>
 *   <li>Consulta paginada do extrato recente no período do Hot Tier (365 dias).</li>
 * </ul>
 */
@Repository("lancamentoRepository")
public interface LancamentoRepository extends CosmosRepository<LancamentoDocument, String> {

    /**
     * Busca um lançamento por ID (Idempotency-Key) e chave de partição (comercianteId).
     * <p>
     * Utilizado principalmente no fallback da estratégia Insert-First quando ocorre exceção
     * de conflito (HTTP 409) ao tentar inserir uma chave de idempotência repetida.
     * </p>
     *
     * @param id Chave de idempotência da transação.
     * @param comercianteId Identificador do comerciante (Partition Key).
     * @return Optional contendo o documento de lançamento se existente.
     */
    @Query("SELECT * FROM c WHERE c.id = @id AND c.comercianteId = @comercianteId")
    Optional<LancamentoDocument> findByIdAndComercianteId(
            @Param("id") String id,
            @Param("comercianteId") String comercianteId
    );

    /**
     * Consulta paginada do extrato operacional de lançamentos mantidos no Hot Tier.
     *
     * @param comercianteId Identificador do comerciante (Partition Key).
     * @param inicio Timestamp UTC inicial do período.
     * @param fim Timestamp UTC final do período.
     * @param pageable Configuração de paginação Spring Data.
     * @return Página contendo a lista de documentos de lançamento.
     */
    @Query("SELECT * FROM c WHERE c.comercianteId = @comercianteId AND c.dataHoraLancamento >= @inicio AND c.dataHoraLancamento <= @fim ORDER BY c.dataHoraLancamento DESC")
    Page<LancamentoDocument> findByComercianteIdAndDataHoraLancamentoBetween(
            @Param("comercianteId") String comercianteId,
            @Param("inicio") Instant inicio,
            @Param("fim") Instant fim,
            Pageable pageable
    );
}
