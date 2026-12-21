package com.gec.commons.types;

import java.util.Locale;

/**
 * <p>OS Types enum.</p>
 */
public enum OSTypes {
    Windows,
    Linux,
    MacOS,
    Other;

    /**
     * <p>Get the machine operational system.</p>
     *
     * @param osName - the System.getProperty value of 'os.name'.
     * @return the os type.
     */
    public static OSTypes getOSType(String osName) {
        assert osName != null && !osName.isBlank() : "osName cannot be null or blank";
        final String str = osName.trim().toLowerCase(Locale.ROOT);
        OSTypes osType;
        if(str.contains("mac") || str.contains("darwin")) {
            osType = OSTypes.MacOS;
        } else if(str.contains("windows")) {
            osType = OSTypes.Windows;
        } else if(str.contains("nux")) {
            osType = OSTypes.Linux;
        } else {
            osType = OSTypes.Other;
        }
        return osType;
    }
}

