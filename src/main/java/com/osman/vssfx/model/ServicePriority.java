package com.osman.vssfx.model;

public enum ServicePriority {
    LOW("Düşük"),
    NORMAL("Normal"),
    HIGH("Yüksek"),
    URGENT("Acil");

    private final String label;

    ServicePriority(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static ServicePriority fromDb(String raw) {
        if (raw == null || raw.isBlank()) return NORMAL;
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (Exception ignored) {
            return NORMAL;
        }
    }

    @Override
    public String toString() {
        return label;
    }
}
