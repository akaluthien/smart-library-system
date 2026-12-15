package com.smartlibrary.model.enums;

public enum PenaltyStatus {
    UNPAID("Ödenmedi"),
    PAID("Ödendi"),
    WAIVED("Affedildi");

    private final String label;

    PenaltyStatus(String label) {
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
