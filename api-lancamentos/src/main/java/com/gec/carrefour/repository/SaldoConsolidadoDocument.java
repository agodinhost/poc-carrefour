package com.gec.carrefour.repository;

import com.azure.spring.data.cosmos.core.mapping.Container;
import com.azure.spring.data.cosmos.core.mapping.PartitionKey;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gec.carrefour.domain.Moeda;
import org.springframework.data.annotation.Id;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Mapeamento de Persistência NoSQL do Container 'SaldosDiarios' no Azure Cosmos DB.
 * <p>
 * Representa a projeção do modelo de leitura (Read Side / Financial Accounting) acumulada assincronamente.
 * </p>
 * <p>
 * Estrutura de Armazenamento NoSQL:
 * <ul>
 *   <li><b>Chave de Partição (@PartitionKey):</b> /comercianteId - Agrupa os saldos diários do mesmo comerciante.</li>
 *   <li><b>Chave Primária (@Id):</b> Montada no formato determinístico '{comercianteId}_{dataConsolidacao}' para habilitar Point Reads (1 RU / <10ms).</li>
 *   <li><b>Retenção (TTL):</b> A política de expurgo (730 dias / 2 anos) é gerenciada no contêiner do Cosmos DB.</li>
 * </ul>
 */
@Container(containerName = "SaldosDiarios", autoCreateContainer = false)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SaldoConsolidadoDocument {

    /**
     * Chave primária determinística (ex: "merchant-789234_2026-12-06").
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
     * Data civil de referência da apuração (formato YYYY-MM-DD).
     */
    @JsonProperty("dataConsolidacao")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private LocalDate dataConsolidacao;

    /**
     * Somatório acumulado de entradas de crédito.
     */
    @JsonProperty("totalCreditos")
    private BigDecimal totalCreditos;

    /**
     * Somatório acumulado de saídas de débito.
     */
    @JsonProperty("totalDebitos")
    private BigDecimal totalDebitos;

    /**
     * Saldo líquido acumulado ao final do dia (totalCreditos - totalDebitos).
     */
    @JsonProperty("saldoFinal")
    private BigDecimal saldoFinal;

    /**
     * Código da moeda (BRL).
     */
    @JsonProperty("moeda")
    private Moeda moeda;

    /**
     * Timestamp ISO 8601 em UTC da última atualização efetuada pelo worker.
     */
    @JsonProperty("ultimaAtualizacao")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant ultimaAtualizacao;

    /**
     * Construtor padrão exigido pelo Spring Data / Jackson.
     */
    public SaldoConsolidadoDocument() {
    }

    /**
     * Construtor completo para criação do documento de saldo sem o campo TTL.
     */
    public SaldoConsolidadoDocument(String id, String comercianteId, LocalDate dataConsolidacao,
                                    BigDecimal totalCreditos, BigDecimal totalDebitos,
                                    BigDecimal saldoFinal, Moeda moeda,
                                    Instant ultimaAtualizacao) {
        this.id = id != null ? id : gerarIdDocumento(comercianteId, dataConsolidacao);
        this.comercianteId = comercianteId;
        this.dataConsolidacao = dataConsolidacao;
        this.totalCreditos = totalCreditos;
        this.totalDebitos = totalDebitos;
        this.saldoFinal = saldoFinal;
        this.moeda = moeda;
        this.ultimaAtualizacao = ultimaAtualizacao;
    }

    /**
     * Método utilitário estático para gerar o ID determinístico do documento no Cosmos DB.
     *
     * @param comercianteId    ID do comerciante.
     * @param dataConsolidacao Data da consolidação diária.
     * @return String no formato "{comercianteId}_{dataConsolidacao}".
     */
    public static String gerarIdDocumento(String comercianteId, LocalDate dataConsolidacao) {
        if (comercianteId == null || dataConsolidacao == null) {
            throw new IllegalArgumentException("ComercianteId e DataConsolidacao não podem ser nulos.");
        }
        return comercianteId.trim() + "_" + dataConsolidacao.toString();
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

    public LocalDate getDataConsolidacao() {
        return dataConsolidacao;
    }

    public void setDataConsolidacao(LocalDate dataConsolidacao) {
        this.dataConsolidacao = dataConsolidacao;
    }

    public BigDecimal getTotalCreditos() {
        return totalCreditos;
    }

    public void setTotalCreditos(BigDecimal totalCreditos) {
        this.totalCreditos = totalCreditos;
    }

    public BigDecimal getTotalDebitos() {
        return totalDebitos;
    }

    public void setTotalDebitos(BigDecimal totalDebitos) {
        this.totalDebitos = totalDebitos;
    }

    public BigDecimal getSaldoFinal() {
        return saldoFinal;
    }

    public void setSaldoFinal(BigDecimal saldoFinal) {
        this.saldoFinal = saldoFinal;
    }

    public Moeda getMoeda() {
        return moeda;
    }

    public void setMoeda(Moeda moeda) {
        this.moeda = moeda;
    }

    public Instant getUltimaAtualizacao() {
        return ultimaAtualizacao;
    }

    public void setUltimaAtualizacao(Instant ultimaAtualizacao) {
        this.ultimaAtualizacao = ultimaAtualizacao;
    }
}
