package com.gec.commons.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Domain enums tests")
class DomainEnumsTest {

    @Test
    void moedaDeveExporCodigoEDescricao() {
        assertThat(Moeda.BRL.getCodigo()).isEqualTo("BRL");
        assertThat(Moeda.BRL.getDescricao()).isEqualTo("Real Brasileiro");
    }

    @Test
    void moedaFromCodigoDeveTratarCasoECodigoInvalido() {
        assertThat(Moeda.fromCodigo(null)).isNull();
        assertThat(Moeda.fromCodigo("  ")).isNull();
        assertThat(Moeda.fromCodigo(" brl ")).isEqualTo(Moeda.BRL);
        assertThat(Moeda.fromCodigo("usd")).isEqualTo(Moeda.USD);
        assertThatThrownBy(() -> Moeda.fromCodigo("XYZ"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("XYZ");
    }

    @Test
    void tipoLancamentoDeveExporValorEDescricao() {
        assertThat(TipoLancamento.CREDITO.getValor()).isEqualTo("CREDITO");
        assertThat(TipoLancamento.CREDITO.getDescricao()).isEqualTo("Entrada de Caixa / Crédito");
    }

    @Test
    void tipoLancamentoFromValorDeveTratarCasoEValorInvalido() {
        assertThat(TipoLancamento.fromValor(null)).isNull();
        assertThat(TipoLancamento.fromValor("  ")).isNull();
        assertThat(TipoLancamento.fromValor(" credito ")).isEqualTo(TipoLancamento.CREDITO);
        assertThat(TipoLancamento.fromValor("DEBITO")).isEqualTo(TipoLancamento.DEBITO);
        assertThatThrownBy(() -> TipoLancamento.fromValor("PIX"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("PIX");
    }
}
