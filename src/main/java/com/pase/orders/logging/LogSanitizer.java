package com.pase.orders.logging;

public final class LogSanitizer {

    private static final int MAX_LENGTH = 200;

    private LogSanitizer() {
    }

    public static String clean(Object value) {
        if (value == null) {
            return null;
        }
        String text = value.toString().replaceAll("[\\r\\n\\t]", "_");
        return text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH) + "..." : text;
    }
}
