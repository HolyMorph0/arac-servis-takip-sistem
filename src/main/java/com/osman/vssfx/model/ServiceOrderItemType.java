package com.osman.vssfx.model;

public enum ServiceOrderItemType {
    PART("Parça"),
    LABOR("İşçilik"),
    SERVICE("Servis"),
    OTHER("Diğer");

    private final String label;

    ServiceOrderItemType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isStockRelated() {
        return this == PART;
    }

    public static ServiceOrderItemType fromDb(String raw) {
        if (raw == null || raw.isBlank()) return LABOR;
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (Exception ignored) {
            return LABOR;
        }
    }

    @Override
    public String toString() {
        return label;
    }
}
