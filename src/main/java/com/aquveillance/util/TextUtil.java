package com.aquveillance.util;

/** Small String-handling helpers (trim, split, substring, charAt, matches). */
public final class TextUtil {
    private TextUtil() { }

    /** "  sankey TANK  " -> "Sankey Tank" */
    public static String toTitleCase(String raw) {
        if (raw == null) return "";
        String[] words = raw.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase());
        }
        return sb.toString();
    }

    public static boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }

    /** Indian mobile numbers: exactly 10 digits. */
    public static boolean isValidPhone(String phone) {
        return phone != null && phone.trim().matches("\\d{10}");
    }

    public static String csvEscape(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
