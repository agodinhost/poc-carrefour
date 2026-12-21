package com.gec.carrefour.config;

import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;
import static com.gec.commons.XString.firstNonBlank;
import static com.gec.commons.types.OSTypes.getOSType;

import com.gec.commons.types.OSTypes;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.UUID;

@ConfigurationProperties(prefix = "internal.runtime")
public class RuntimeConfig {

    public final int instanceId;

    public final String osName;
    public final OSTypes osType;
    public final String hostName;
    public final String hostNameId;
    private final String hostNameProp;
    private final String computerNameProp;
    private final String containerAppReplicaNameProp;
    private final String uuid;

    private static final String UNKNOWN = "unknown";

    public RuntimeConfig(
            @DefaultValue(UNKNOWN)
            String osName,
            String hostName,
            String computerName,
            String containerAppReplicaName
    ) {
        this.osName = osName.toLowerCase(Locale.ROOT);
        this.osType = getOSType(osName);
        this.hostNameProp = hostName;
        this.computerNameProp = computerName;
        this.containerAppReplicaNameProp = containerAppReplicaName;
        this.uuid = UUID.randomUUID().toString().substring(0, 8);
        this.hostName = getHostName();
        this.hostNameId = this.hostName + "-" + uuid;

        this.instanceId = getInstanceId(RuntimeConfig.class);
        final var log = createLogger(RuntimeConfig.class);
        log.debug("#{}, === begin", instanceId);
        log.info("#{}, osName={}", instanceId, this.osName);
        log.info("#{}, osType={}", instanceId, this.osType);
        log.info("#{}, hostName={}", instanceId, this.hostName);
        log.info("#{}, hostNameId={}", instanceId, hostNameId);
        log.debug("#{}, hostNameProp={}", instanceId, hostNameProp);
        log.debug("#{}, computerNameProp={}", instanceId, computerNameProp);
        log.debug("#{}, containerAppReplicaNameProp={}", instanceId, containerAppReplicaNameProp);
        log.debug("#{}, uuid={}", instanceId, uuid);
        log.debug("#{}, === end", instanceId);
    }

    /**
     * Returns the machine or container hostname.
     *
     * <table>
     *   <caption>Hostname resolution priority</caption>
     *   <tr><th>Environment</th><th>Source</th></tr>
     *   <tr><td>Azure Container Apps</td><td>CONTAINER_APP_REPLICA_NAME</td></tr>
     *   <tr><td>Linux/Docker</td><td>HOSTNAME</td></tr>
     *   <tr><td>Windows</td><td>COMPUTERNAME</td></tr>
     *   <tr><td>Fallback</td><td>InetAddress</td></tr>
     * </table>
     *
     * @return the resolved hostname or "unknown".
     */
    private String getHostName() {
        final var host = firstNonBlank(
                containerAppReplicaNameProp,
                hostNameProp,
                computerNameProp
        );
        if(host != null) {
            return host;
        }
        try {
            /* Fallback. */
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException ex) {
            return "unknown";
        }
    }
}