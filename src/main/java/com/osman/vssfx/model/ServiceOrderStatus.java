package com.osman.vssfx.model;

public enum ServiceOrderStatus {
    NEW("Yeni"),
    INSPECTION("Kontrolde"),
    REPAIR("Onarımda"),
    WAITING_PART("Parça Bekliyor"),
    COMPLETED("Tamamlandı"),
    DELIVERED("Teslim Edildi"),
    CANCELLED("İptal");

    private final String label;

    ServiceOrderStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isOpen() {
        return this != DELIVERED && this != CANCELLED;
    }

    public static ServiceOrderStatus fromDb(String raw) {
        if (raw == null || raw.isBlank()) return NEW;
        try {
            return valueOf(raw.trim().toUpperCase());
        } catch (Exception ignored) {
            return NEW;
        }
    }

    @Override
    public String toString() {
        return label;
    }
}
