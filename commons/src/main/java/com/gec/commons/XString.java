package com.gec.commons;

import java.util.Arrays;

/**
 * <p>Utility class for string manipulation related functions.</p>
 */
public final class XString {

    /**
     * <p>Private constructor.</p>
     */
    private XString() {
        /* private constructor, should not be instantiated! */
    }

    /**
     * <p>Format a string with a head mask of n chars.</p>
     *
     * @param str - the string to be masked.
     * @param len - the number of chars to mask.
     * @return the masked string.
     */
    public static String maskHead(String str, int len) {
        if(str == null || len < 1 || str.length() < len) return str;
        char[] chars = str.toCharArray();
        Arrays.fill(chars, 0, chars.length - len, '*');
        return new String(chars);
    }

    /**
     * <p>Format a string with a tail mask of n chars.</p>
     *
     * @param str - the string to be masked.
     * @param len - the number of chars to mask.
     * @return the masked string.
     */
    public static String maskTail(String str, int len) {
        if(str == null || len < 1 || str.length() < len) return str;
        char[] chars = str.toCharArray();
        Arrays.fill(chars, len, chars.length, '*');
        return new String(chars);
    }

    /**
     * <p>Format a string with both a head and tail mask of n chars.</p>
     *
     * @param str - the string to be masked.
     * @param len - the number of chars to mask.
     * @return the masked string.
     */
    public static String mask(String str, int len) {
        if(str == null || len < 1 || str.length() < len) return str;
        char[] chars = str.toCharArray();
        Arrays.fill(chars, len, chars.length - len, '*');
        return new String(chars);
    }

    /**
     * <p>CASE SENSITIVE.</p>
     *
     * @param props the string with all properties.
     * @param key   the key of the target property.
     * @param len   the len of the mask.
     * @return the masked properties.
     */
    public static String propertyMask(String props, String key, int len) {
        if(props == null || len < 1 || props.length() < len) return props;

        final int idxB = props.indexOf(key);
        if(idxB > -1) {

            final String value;
            final String after;
            final String before = props.substring(0, idxB);
            String prop = props.substring(idxB);

            final int idxA = prop.indexOf(";");
            if(idxA < 0) {
                after = "";
            } else {
                after = prop.substring(idxA);
                prop = prop.substring(0, idxA);
            }

            final int idxV = prop.indexOf("=");
            if(idxV < 0) {
                value = "";
            } else {
                value = prop.substring(idxV + 1);
                prop = prop.substring(0, idxV + 1);
            }

            return before + prop + mask(value, len) + after;
        }
        return props;
    }

    /**
     * Returns the first non-blank value.
     *
     * @param values candidate values in priority order.
     * @return the first non-blank value, or null if none exists.
     */
    public static String firstNonBlank(
            String... values
    ) {
        for(String value : values) {
            if(value != null && !value.isBlank()) {
                return value.strip();
            }
        }
        return null;
    }
}
