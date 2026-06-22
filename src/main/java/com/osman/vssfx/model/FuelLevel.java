package com.osman.vssfx.model;

public enum FuelLevel {
    EMPTY("Boş"),
    QUARTER("Çeyrek"),
    HALF("Yarım"),
    THREE_QUARTER("Üç Çeyrek"),
    FULL("Tam");

    private final String label;

    FuelLevel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static FuelLevel fromDb(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (Exception ignored) {
            return null;
        }
    }

    @Override
    public String toString() {
        return label;
    }
}
