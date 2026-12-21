package com.gec.commons.types;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("OSTypes tests")
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class OSTypesTest {

    @Test
    void getOSTypeDeveIdentificarSistemasOperacionais() {
        assertThat(OSTypes.getOSType("Windows 10")).isEqualTo(OSTypes.Windows);
        assertThat(OSTypes.getOSType("  WINDOWS ")).isEqualTo(OSTypes.Windows);
        assertThat(OSTypes.getOSType("Linux")).isEqualTo(OSTypes.Linux);
        assertThat(OSTypes.getOSType(" Mac OS X ")).isEqualTo(OSTypes.MacOS);
        assertThat(OSTypes.getOSType("Darwin")).isEqualTo(OSTypes.MacOS);
        assertThat(OSTypes.getOSType("Solaris")).isEqualTo(OSTypes.Other);
        assertThat(OSTypes.values()).hasSize(4);
        assertThat(OSTypes.valueOf("Linux")).isEqualTo(OSTypes.Linux);
    }

    @Test
    void getOSTypeDeveFalharComEntradaNulaOuEmBranco() {
        assertThatThrownBy(() -> OSTypes.getOSType(null)).isInstanceOf(AssertionError.class);
        assertThatThrownBy(() -> OSTypes.getOSType("  ")).isInstanceOf(AssertionError.class);
    }
}
