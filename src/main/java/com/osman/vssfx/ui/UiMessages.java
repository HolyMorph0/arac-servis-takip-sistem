package com.osman.vssfx.ui;

import java.sql.SQLException;

/**
 * UI katmanında teknik exception mesajlarını doğrudan kullanıcıya göstermemek için ortak yardımcı sınıf.
 * Gerçek hata console/log tarafına yazılır, kullanıcıya anlaşılır ve profesyonel mesaj döner.
 */
public final class UiMessages {

    private UiMessages() {}

    public static void log(String context, Throwable error) {
        System.err.println("[VSSFX] " + safe(context));
        if (error != null) error.printStackTrace(System.err);
    }

    public static String friendly(String action, Throwable error) {
        Throwable root = rootCause(error);

        if (root instanceof IllegalArgumentException || root instanceof IllegalStateException) {
            String m = clean(root.getMessage());
            return m.isBlank() ? fallback(action) : m;
        }

        if (root instanceof SQLException || looksLikeSqlError(root)) {
            return "Veriler işlenirken bir veritabanı hatası oluştu. Lütfen database kurulumunu ve bağlantı ayarlarını kontrol edin.";
        }

        String message = clean(root == null ? null : root.getMessage());
        if (message.isBlank()) return fallback(action);

        if (containsTechnicalDetails(message)) return fallback(action);

        return message;
    }

    public static String loadFailed(String entityName, Throwable error) {
        Throwable root = rootCause(error);
        if (root instanceof SQLException || looksLikeSqlError(root)) {
            return entityName + " yüklenemedi. Lütfen veritabanı bağlantısını ve tablo kurulumunu kontrol edin.";
        }
        return friendly(entityName + " yükleme", error);
    }

    private static String fallback(String action) {
        String a = clean(action);
        if (a.isBlank()) return "Beklenmeyen bir hata oluştu.";
        return a + " sırasında beklenmeyen bir hata oluştu.";
    }

    private static Throwable rootCause(Throwable t) {
        if (t == null) return null;
        Throwable current = t;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current;
    }

    private static boolean looksLikeSqlError(Throwable t) {
        if (t == null) return false;
        String className = t.getClass().getName().toLowerCase();
        String msg = clean(t.getMessage()).toLowerCase();
        return className.contains("sql")
                || msg.contains("sql")
                || msg.contains("jdbc")
                || msg.contains("mysql")
                || msg.contains("doesn't exist")
                || msg.contains("unknown column")
                || msg.contains("duplicate entry")
                || msg.contains("foreign key")
                || msg.contains("cannot add or update")
                || msg.contains("connection")
                || msg.contains("communications link failure");
    }

    private static boolean containsTechnicalDetails(String message) {
        String m = message.toLowerCase();
        return m.contains("com.mysql")
                || m.contains("java.sql")
                || m.contains("jdbc")
                || m.contains("sqlsyntaxerrorexception")
                || m.contains("table '")
                || m.contains("column '")
                || m.contains("stacktrace")
                || m.contains("exception");
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
