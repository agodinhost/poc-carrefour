package com.gec.carrefour.config;

import static com.gec.commons.types.OSTypes.getOSType;
import static com.gec.commons.XLog.createLogger;
import static com.gec.commons.XLog.getInstanceId;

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
        this.uuid = UUID.randomUUID().toString();
        this.hostName = getHostName();
        this.hostNameId = this.hostName + "-" + uuid;

        this.instanceId = getInstanceId(RuntimeConfig.class);
        final var log = createLogger(RuntimeConfig.class);
        log.debug("#{}, === begin", instanceId);
        log.info("#{}, osName={}", instanceId, osName);
        log.info("#{}, osType={}", instanceId, osType);
        log.info("#{}, hostName={}", instanceId, hostName);
        log.info("#{}, hostNameId={}", instanceId, hostNameId);
        log.debug("#{}, hostNameProp={}", instanceId, hostNameProp);
        log.debug("#{}, computerNameProp={}", instanceId, computerNameProp);
        log.debug("#{}, containerAppReplicaNameProp={}", instanceId, containerAppReplicaNameProp);
        log.debug("#{}, uuid={}", instanceId, uuid);
        log.debug("#{}, === end", instanceId);
    }

    ///
    /// Returns the machine or container hostname.
    ///
    /// | Ambiente             | Fonte preferencial |
    /// |----------------------|--------------------|
    /// | Azure Container Apps | CONTAINER_APP_REPLICA_NAME |
    /// | Linux/Docker         | HOSTNAME           |
    /// | Windows local        | COMPUTERNAME       |
    /// | Fallback             | InetAddress.getLocalHost().getHostName() |
    ///
    /// @return the hostname or "unknown" when unavailable.
    ///
    private String getHostName() {
        String host;
        if(containerAppReplicaNameProp != null && !containerAppReplicaNameProp.isBlank()) {
            host = containerAppReplicaNameProp;

        } else if(hostNameProp != null && !hostNameProp.isBlank()) {
            host = hostNameProp;

        } else if(computerNameProp != null && !computerNameProp.isBlank()) {
            host = computerNameProp;

        } else {
            try {
                /* Fallback. */
                host = InetAddress.getLocalHost().getHostName();
            } catch (UnknownHostException ex) {
                host = "unknown";
            }
        }
        return host;
    }
}