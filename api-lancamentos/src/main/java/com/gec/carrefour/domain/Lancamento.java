package com.gec.carrefour.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Entidade de Domínio representando um Lançamento Financeiro (Crédito ou Débito).
 * <p>
 * No contexto de Domain-Driven Design (DDD) e arquitetura CQRS (Write Side / Position Keeping),
 * este objeto encapsula o registro imutável de uma movimentação financeira individual de um comerciante.
 * </p>
 * <p>
 * Principais regras de negócio do domínio:
 * <ul>
 *   <li>Todo lançamento deve ter um comerciante válido (comercianteId).</li>
 *   <li>O valor monetário deve ser estritamente maior que zero.</li>
 *   <li>O tipo de lançamento deve ser CREDITO ou DEBITO.</li>
 *   <li>A chave de idempotência garante a unicidade do registro no sistema.</li>
 * </ul>
 */
public class Lancamento {

    /**
     * Chave de Idempotência (UUID v4 ou String alfanumérica única).
     * Atua como identificador único da transação financeira no domínio.
     */
    private final String id;

    /**
     * Identificador único do comerciante (Merchant ID).
     * Utilizado como Chave de Partição (Partition Key) no armazenamento NoSQL.
     */
    private final String comercianteId;

    /**
     * Tipo da operação financeira (CREDITO ou DEBITO).
     */
    private final TipoLancamento tipoLancamento;

    /**
     * Valor monetário da transação financeira (deve ser positivo e com até 2 casas decimais).
     */
    private final BigDecimal valor;

    /**
     * Código da moeda segundo a ISO 4217 (ex: BRL).
     */
    private final Moeda moeda;

    /**
     * Descrição opcional ou histórico descritivo da transação.
     */
    private final String descricao;

    /**
     * Timestamp UTC de registro da transação.
     */
    private final Instant dataHoraLancamento;

    /**
     * Construtor completo da entidade de domínio com validação rigorosa de regras de negócio.
     *
     * @param id                 Chave de idempotência única (não nula/em branco)
     * @param comercianteId      ID do comerciante (não nulo/em branco)
     * @param tipoLancamento     Tipo de operação (CREDITO ou DEBITO)
     * @param valor              Valor monetário (maior que zero)
     * @param moeda              Moeda da transação (não nula)
     * @param descricao          Descrição opcional
     * @param dataHoraLancamento Data e hora de criação do lançamento
     */
    public Lancamento(String id, String comercianteId, TipoLancamento tipoLancamento,
                      BigDecimal valor, Moeda moeda, String descricao, Instant dataHoraLancamento) {
        validarRegrasDominio(id, comercianteId, tipoLancamento, valor, moeda);

        this.id = id.trim();
        this.comercianteId = comercianteId.trim();
        this.tipoLancamento = tipoLancamento;
        this.valor = valor;
        this.moeda = moeda;
        this.descricao = descricao != null ? descricao.trim() : "";
        this.dataHoraLancamento = dataHoraLancamento != null ? dataHoraLancamento : Instant.now();
    }

    /**
     * Valida as invariantes do domínio para garantir a integridade do Lançamento Financeiro.
     */
    private void validarRegrasDominio(String id, String comercianteId, TipoLancamento tipoLancamento,
                                      BigDecimal valor, Moeda moeda) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("A chave de idempotência (id) é obrigatória para o lançamento.");
        }
        if (comercianteId == null || comercianteId.isBlank()) {
            throw new IllegalArgumentException("O ID do comerciante é obrigatório para o lançamento.");
        }
        if (tipoLancamento == null) {
            throw new IllegalArgumentException("O tipo de lançamento (CREDITO ou DEBITO) é obrigatório.");
        }
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("O valor do lançamento deve ser maior que zero.");
        }
        if (moeda == null) {
            throw new IllegalArgumentException("A moeda da transação é obrigatória.");
        }
    }

    public String getId() {
        return id;
    }

    public String getComercianteId() {
        return comercianteId;
    }

    public TipoLancamento getTipoLancamento() {
        return tipoLancamento;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public Moeda getMoeda() {
        return moeda;
    }

    public String getDescricao() {
        return descricao;
    }

    public Instant getDataHoraLancamento() {
        return dataHoraLancamento;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Lancamento that = (Lancamento) o;
        return Objects.equals(id, that.id) && Objects.equals(comercianteId, that.comercianteId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, comercianteId);
    }

    @Override
    public String toString() {
        return "Lancamento{" +
                "id='" + id + "' " +
                ", comercianteId='" + comercianteId + "' " +
                ", tipoLancamento=" + tipoLancamento +
                ", valor=" + valor +
                ", moeda=" + moeda +
                ", dataHoraLancamento=" + dataHoraLancamento +
                '}';
    }
}
