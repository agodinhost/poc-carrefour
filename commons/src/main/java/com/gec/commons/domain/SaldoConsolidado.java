package com.gec.commons.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Modelo de Persistência NoSQL do Container 'SaldosDiarios' no Azure Cosmos DB.
 * <p>
 * Representa a projeção do modelo de leitura (Read Side / Financial Accounting) acumulada assincronamente.
 * </p>
 * <p>
 * Classe POJO simples, serializada pelo SDK Java do Cosmos DB. Não usa anotações do Spring Data.
 * </p>
 * <p>
 * Estrutura de Armazenamento NoSQL:
 * <ul>
 *   <li><b>Chave de Partição:</b> /comercianteId - Agrupa os saldos diários do mesmo comerciante.</li>
 *   <li><b>Chave Primária:</b> Montada no formato determinístico '{comercianteId}_{dataConsolidacao}' para habilitar Point Reads (1 RU / &lt;10ms).</li>
 *   <li><b>Retenção (TTL):</b> A política de expurgo (730 dias / 2 anos) é gerenciada no contêiner do Cosmos DB.</li>
 * </ul>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class SaldoConsolidado {

    /**
     * Chave primária determinística (ex: "merchant-789234_2026-12-06").
     */
    @JsonProperty("id")
    private String id;

    /**
     * Chave de Partição (Partition Key) do container.
     */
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
     * Construtor padrão exigido pelo serializador do SDK.
     */
    public SaldoConsolidado() {
    }

    /**
     * Construtor completo para criação do documento de saldo sem o campo TTL.
     */
    public SaldoConsolidado(
            String id,
            String comercianteId,
            LocalDate dataConsolidacao,
            BigDecimal totalCreditos,
            BigDecimal totalDebitos,
            BigDecimal saldoFinal,
            Moeda moeda,
            Instant ultimaAtualizacao
    ) {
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
        return comercianteId.trim() + "_" + dataConsolidacao;
    }

    /**
     * Acumula um novo lançamento no saldo diário consolidado.
     * <p>
     * Atualiza os totais de créditos e débitos, recalcula o saldo líquido e marca o horário
     * da última atualização.
     * </p>
     *
     * @param tipoLancamento Tipo da operação (CREDITO ou DEBITO).
     * @param valor          Valor monetário a ser acumulado.
     */
    public void acumularOperacao(TipoLancamento tipoLancamento, BigDecimal valor) {
        if (tipoLancamento == null || valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Tipo de lançamento e valor positivo são obrigatórios para acumular saldo.");
        }

        if (TipoLancamento.CREDITO.equals(tipoLancamento)) {
            this.totalCreditos = valorOuZero(this.totalCreditos).add(valor);
            this.saldoFinal = valorOuZero(this.saldoFinal).add(valor);
        } else if (TipoLancamento.DEBITO.equals(tipoLancamento)) {
            this.totalDebitos = valorOuZero(this.totalDebitos).add(valor);
            this.saldoFinal = valorOuZero(this.saldoFinal).subtract(valor);
        }

        this.ultimaAtualizacao = Instant.now();
    }

    private static BigDecimal valorOuZero(BigDecimal valor) {
        return valor != null ? valor : BigDecimal.ZERO;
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
