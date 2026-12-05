package com.example.fraud.common.pii;

import java.util.regex.Pattern;

/**
 * Masking helpers so personal data never reaches logs or storage in full.
 * Card numbers must never enter the system; {@link #looksLikePan(String)} lets intake reject them.
 */
public final class PiiMasking {

    private static final Pattern IPV4 = Pattern.compile("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$");
    private static final Pattern PAN_CANDIDATE = Pattern.compile("(?:\\d[ -]?){13,19}");

    private PiiMasking() {
    }

    /**
     * Masks an IP address: IPv4 keeps the /24 network ({@code 203.0.113.0}), IPv6 keeps the first
     * three groups ({@code 2001:db8:85a3::}). Returns {@code null} for null input and
     * {@code "masked"} for anything unrecognised.
     */
    public static String maskIp(String ip) {
        if (ip == null || ip.isBlank()) {
            return null;
        }
        String trimmed = ip.trim();
        var v4 = IPV4.matcher(trimmed);
        if (v4.matches()) {
            return v4.group(1) + "." + v4.group(2) + "." + v4.group(3) + ".0";
        }
        if (trimmed.contains(":")) {
            String[] groups = trimmed.split(":", -1);
            StringBuilder sb = new StringBuilder();
            int kept = 0;
            for (String g : groups) {
                if (g.isEmpty() || kept == 3) {
                    break;
                }
                sb.append(g).append(':');
                kept++;
            }
            return sb.append(':').toString();
        }
        return "masked";
    }

    /** True if the value contains a digit run that passes the Luhn check (likely a card number). */
    public static boolean looksLikePan(String value) {
        if (value == null) {
            return false;
        }
        var m = PAN_CANDIDATE.matcher(value);
        while (m.find()) {
            String digits = m.group().replaceAll("[ -]", "");
            if (digits.length() >= 13 && digits.length() <= 19 && luhn(digits)) {
                return true;
            }
        }
        return false;
    }

    /** Masks an identifier for logs: keeps the last 4 characters. */
    public static String maskId(String value) {
        if (value == null) {
            return null;
        }
        if (value.length() <= 4) {
            return "****";
        }
        return "****" + value.substring(value.length() - 4);
    }

    private static boolean luhn(String digits) {
        int sum = 0;
        boolean dbl = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (dbl) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }
}
