package com.gec.commons;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gec.commons.exceptions.RegraNegocioException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

@DisplayName("XDateBR parser tests")
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class XDateBRTest {

    @Test
    void deveInterpretarFormatoBrasileiro() {
        assertThat(XDateBR.parse("13/12/2026", "data")).isEqualTo(LocalDate.of(2026, 12, 13));
    }

    @Test
    void deveAceitarFormatoIsoComoFallback() {
        assertThat(XDateBR.parse("2026-12-13", "data")).isEqualTo(LocalDate.of(2026, 12, 13));
    }

    @Test
    void deveRejeitarValorNuloOuBlank() {
        assertThatThrownBy(() -> XDateBR.parse(null, "dataInicio"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("dataInicio");
        assertThatThrownBy(() -> XDateBR.parse("   ", "dataInicio"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("dataInicio");
    }

    @Test
    void deveRejeitarDataBrasileiraInexistente() {
        assertThatThrownBy(() -> XDateBR.parse("31/02/2026", "data"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("31/02/2026");
    }

    @Test
    void deveRejeitarFormatoInvalido() {
        assertThatThrownBy(() -> XDateBR.parse("13-12-2026", "data"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("dd/MM/yyyy");
    }
}
