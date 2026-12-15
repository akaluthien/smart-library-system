package com.smartlibrary.model.enums;

public enum WaitlistStatus {
    WAITING("Sırada"),
    NOTIFIED("Kopya Ayrıldı"),
    FULFILLED("Teslim Alındı"),
    CANCELLED("İptal Edildi"),
    EXPIRED("Süresi Doldu");

    private final String label;

    WaitlistStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
