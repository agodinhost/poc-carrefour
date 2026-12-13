package com.gec.carrefour.repository;

import com.azure.spring.data.cosmos.core.mapping.Container;
import com.azure.spring.data.cosmos.core.mapping.PartitionKey;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gec.carrefour.domain.Moeda;
import com.gec.carrefour.domain.TipoLancamento;
import org.springframework.data.annotation.Id;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Mapeamento de Persistência NoSQL do Container 'Lancamentos' no Azure Cosmos DB.
 * <p>
 * Representa o modelo de escrita (Write Side / Position Keeping) gravado de forma imutável no Hot Tier.
 * </p>
 * <p>
 * Estrutura de Armazenamento NoSQL:
 * <ul>
 *   <li><b>Chave de Partição (@PartitionKey):</b> /comercianteId - Agrupa os dados do mesmo comerciante na mesma partição física.</li>
 *   <li><b>Chave Primária (@Id):</b> Preenchida com a Idempotency-Key enviada na requisição, garantindo unicidade nativa NoSQL.</li>
 *   <li><b>Retenção (TTL):</b> A política de expurgo (365 dias) é gerenciada diretamente na infraestrutura do contêiner do Cosmos DB, sem necessidade de atributo na classe Java.</li>
 * </ul>
 */
@Container(containerName = "Lancamentos", autoCreateContainer = false)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LancamentoDocument {

    /**
     * Chave primária única do documento no Cosmos DB (preenchida com a Idempotency-Key).
     */
    @Id
    @JsonProperty("id")
    private String id;

    /**
     * Chave de Partição (Partition Key) do container.
     */
    @PartitionKey
    @JsonProperty("comercianteId")
    private String comercianteId;

    /**
     * Indicador de Crédito ou Débito (CREDITO / DEBITO).
     */
    @JsonProperty("tipoLancamento")
    private TipoLancamento tipoLancamento;

    /**
     * Valor numérico da transação financeira.
     */
    @JsonProperty("valor")
    private BigDecimal valor;

    /**
     * Código ISO 4217 da moeda (ex: BRL).
     */
    @JsonProperty("moeda")
    private Moeda moeda;

    /**
     * Descrição ou histórico do lançamento.
     */
    @JsonProperty("descricao")
    private String descricao;

    /**
     * Timestamp ISO 8601 em UTC da ocorrência da transação.
     */
    @JsonProperty("dataHoraLancamento")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant dataHoraLancamento;

    /**
     * Construtor padrão exigido pelo Spring Data / Jackson.
     */
    public LancamentoDocument() {
    }

    /**
     * Construtor completo para criação do documento sem o campo TTL.
     */
    public LancamentoDocument(
            String id,
            String comercianteId,
            TipoLancamento tipoLancamento,
            BigDecimal valor,
            Moeda moeda,
            String descricao,
            Instant dataHoraLancamento
    ) {
        this.id = id;
        this.comercianteId = comercianteId;
        this.tipoLancamento = tipoLancamento;
        this.valor = valor;
        this.moeda = moeda;
        this.descricao = descricao;
        this.dataHoraLancamento = dataHoraLancamento;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getComercianteId() {
        return comercianteId;
    }

    public void setComercianteId(String comercianteId) {
        this.comercianteId = comercianteId;
    }

    public TipoLancamento getTipoLancamento() {
        return tipoLancamento;
    }

    public void setTipoLancamento(TipoLancamento tipoLancamento) {
        this.tipoLancamento = tipoLancamento;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public Moeda getMoeda() {
        return moeda;
    }

    public void setMoeda(Moeda moeda) {
        this.moeda = moeda;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public Instant getDataHoraLancamento() {
        return dataHoraLancamento;
    }

    public void setDataHoraLancamento(Instant dataHoraLancamento) {
        this.dataHoraLancamento = dataHoraLancamento;
    }
}
