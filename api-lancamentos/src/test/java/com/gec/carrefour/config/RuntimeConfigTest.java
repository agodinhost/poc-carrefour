package com.gec.carrefour.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import com.gec.commons.types.OSTypes;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.net.InetAddress;
import java.net.UnknownHostException;

@DisplayName("RuntimeConfig tests")
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
class RuntimeConfigTest {

    @Test
    void deveResolverHostNamePorPrioridade() {
        RuntimeConfig config = new RuntimeConfig("Windows 11", "replica-1", "host-1", "comp-1");

        assertThat(config.osName).isEqualTo("windows 11");
        assertThat(config.osType).isEqualTo(OSTypes.Windows);
        assertThat(config.hostName).isEqualTo("replica-1");
        assertThat(config.hostNameUnique).startsWith("replica-1-");
        assertThat(config.hostNameUnique).hasSize("replica-1-".length() + 8);
    }

    @Test
    void deveUsarHostNamePropQuandoReplicaAusente() {
        RuntimeConfig config = new RuntimeConfig("Linux", " ", "host-1", "comp-1");

        assertThat(config.osType).isEqualTo(OSTypes.Linux);
        assertThat(config.hostName).isEqualTo("host-1");
    }

    @Test
    void deveUsarComputerNameQuandoDemaisPropriedadesAusentes() {
        RuntimeConfig config = new RuntimeConfig("Darwin", null, null, "comp-1");

        assertThat(config.osType).isEqualTo(OSTypes.MacOS);
        assertThat(config.hostName).isEqualTo("comp-1");
    }

    @Test
    void deveUsarInetAddressComoFallback() {
        RuntimeConfig config = new RuntimeConfig("unknown", null, null, null);

        assertThat(config.osType).isEqualTo(OSTypes.Other);
        assertThat(config.hostName).isNotBlank();
    }

    @Test
    void deveRetornarUnknownQuandoInetAddressFalha() throws Exception {
        try (MockedStatic<InetAddress> inet = mockStatic(InetAddress.class)) {
            inet.when(InetAddress::getLocalHost).thenThrow(new UnknownHostException("host"));

            RuntimeConfig config = new RuntimeConfig("unknown", null, null, null);

            assertThat(config.hostName).isEqualTo("unknown");
        }
    }
}
