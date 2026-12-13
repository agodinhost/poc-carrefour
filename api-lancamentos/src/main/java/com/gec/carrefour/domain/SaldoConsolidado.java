package com.gec.carrefour.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Agregado de Domínio representando o Saldo Diário Consolidado de um Comerciante.
 * <p>
 * Na arquitetura CQRS (Read Side / Financial Accounting), este objeto representa o consolidado
 * diário calculado assincronamente a partir do processamento de eventos do Cosmos DB Change Feed / Service Bus.
 * </p>
 * <p>
 * Responsabilidades do Domínio:
 * <ul>
 *   <li>Manter a soma acumulada de créditos, débitos e saldo líquido final do dia civil.</li>
 *   <li>Garantir precisão decimal exata usando BigDecimal em cálculos financeiros.</li>
 *   <li>Fornecer a chave determinística para leitura ultra-rápida via Point Read ({comercianteId}_{dataConsolidacao}).</li>
 * </ul>
 */
public class SaldoConsolidado {

    /**
     * Identificador determinístico no formato: {comercianteId}_{dataConsolidacao}.
     * Permite Point Reads ultra-rápidos de 1 RU com latência < 10ms.
     */
    private final String id;

    /**
     * Identificador do comerciante (Partition Key).
     */
    private final String comercianteId;

    /**
     * Data civil de referência da apuração do saldo (formato YYYY-MM-DD).
     */
    private final LocalDate dataConsolidacao;

    /**
     * Total acumulado de operações de Crédito (entradas).
     */
    private BigDecimal totalCreditos;

    /**
     * Total acumulado de operações de Débito (saídas).
     */
    private BigDecimal totalDebitos;

    /**
     * Saldo líquido final do dia civil (totalCreditos - totalDebitos).
     */
    private BigDecimal saldoFinal;

    /**
     * Moeda oficial da apuração (ex: BRL).
     */
    private final Moeda moeda;

    /**
     * Timestamp UTC do último evento processado que atualizou este saldo.
     */
    private Instant ultimaAtualizacao;

    /**
     * Construtor completo da entidade agregada de domínio.
     *
     * @param id                Identificador determinístico único ({comercianteId}_{dataConsolidacao})
     * @param comercianteId     ID do comerciante (Partition Key)
     * @param dataConsolidacao  Data civil da consolidação
     * @param totalCreditos     Acumulado total de créditos
     * @param totalDebitos      Acumulado total de débitos
     * @param saldoFinal        Saldo líquido apurado
     * @param moeda             Moeda da apuração
     * @param ultimaAtualizacao Timestamp da última atualização
     */
    public SaldoConsolidado(String id, String comercianteId, LocalDate dataConsolidacao,
                            BigDecimal totalCreditos, BigDecimal totalDebitos,
                            BigDecimal saldoFinal, Moeda moeda, Instant ultimaAtualizacao) {
        if (comercianteId == null || comercianteId.isBlank()) {
            throw new IllegalArgumentException("O ID do comerciante é obrigatório para o saldo consolidado.");
        }
        if (dataConsolidacao == null) {
            throw new IllegalArgumentException("A data de consolidação é obrigatória.");
        }

        this.comercianteId = comercianteId.trim();
        this.dataConsolidacao = dataConsolidacao;
        this.id = id != null ? id : gerarIdDocumento(this.comercianteId, this.dataConsolidacao);
        this.totalCreditos = totalCreditos != null ? totalCreditos : BigDecimal.ZERO;
        this.totalDebitos = totalDebitos != null ? totalDebitos : BigDecimal.ZERO;
        this.saldoFinal = saldoFinal != null ? saldoFinal : BigDecimal.ZERO;
        this.moeda = moeda != null ? moeda : Moeda.BRL;
        this.ultimaAtualizacao = ultimaAtualizacao != null ? ultimaAtualizacao : Instant.now();
    }

    /**
     * Método de fábrica para inicializar um saldo consolidado zerado para um comerciante em determinada data.
     *
     * @param comercianteId    ID do comerciante
     * @param dataConsolidacao Data civil de consolidação
     * @param moeda            Moeda da apuração
     * @return Nova instância de SaldoConsolidado zerada
     */
    public static SaldoConsolidado criarInicial(String comercianteId, LocalDate dataConsolidacao, Moeda moeda) {
        String idCalculado = gerarIdDocumento(comercianteId, dataConsolidacao);
        return new SaldoConsolidado(
                idCalculado,
                comercianteId,
                dataConsolidacao,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                moeda != null ? moeda : Moeda.BRL,
                Instant.now()
        );
    }

    /**
     * Gera a chave primária determinística para o container de saldos diários.
     *
     * @param comercianteId    ID do comerciante
     * @param dataConsolidacao Data de referência
     * @return Chave no formato "merchant-123_2026-12-13"
     */
    public static String gerarIdDocumento(String comercianteId, LocalDate dataConsolidacao) {
        if (comercianteId == null || dataConsolidacao == null) {
            throw new IllegalArgumentException("ComercianteId e DataConsolidacao são obrigatórios para gerar o ID.");
        }
        return comercianteId.trim() + "_" + dataConsolidacao.toString();
    }

    /**
     * Regra de Domínio: Acumula um novo lançamento no saldo diário consolidado.
     * Atualiza os totais de créditos/débitos, recalculando o saldo líquido e atualizando o timestamp.
     *
     * @param tipoLancamento Tipo da operação (CREDITO ou DEBITO)
     * @param valor          Valor monetário a ser acumulado
     */
    public void acumularOperacao(TipoLancamento tipoLancamento, BigDecimal valor) {
        if (tipoLancamento == null || valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Tipo de lançamento e valor positivo são obrigatórios para acumular saldo.");
        }

        if (TipoLancamento.CREDITO.equals(tipoLancamento)) {
            this.totalCreditos = this.totalCreditos.add(valor);
            this.saldoFinal = this.saldoFinal.add(valor);
        } else if (TipoLancamento.DEBITO.equals(tipoLancamento)) {
            this.totalDebitos = this.totalDebitos.add(valor);
            this.saldoFinal = this.saldoFinal.subtract(valor);
        }

        this.ultimaAtualizacao = Instant.now();
    }

    public String getId() {
        return id;
    }

    public String getComercianteId() {
        return comercianteId;
    }

    public LocalDate getDataConsolidacao() {
        return dataConsolidacao;
    }

    public BigDecimal getTotalCreditos() {
        return totalCreditos;
    }

    public BigDecimal getTotalDebitos() {
        return totalDebitos;
    }

    public BigDecimal getSaldoFinal() {
        return saldoFinal;
    }

    public Moeda getMoeda() {
        return moeda;
    }

    public Instant getUltimaAtualizacao() {
        return ultimaAtualizacao;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SaldoConsolidado that = (SaldoConsolidado) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "SaldoConsolidado{" +
                "id='" + id + "' " +
                ", comercianteId='" + comercianteId + "' " +
                ", dataConsolidacao=" + dataConsolidacao +
                ", totalCreditos=" + totalCreditos +
                ", totalDebitos=" + totalDebitos +
                ", saldoFinal=" + saldoFinal +
                ", moeda=" + moeda +
                ", ultimaAtualizacao=" + ultimaAtualizacao +
                '}';
    }
}
