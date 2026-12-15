package com.smartlibrary.model.enums;

public enum LoanStatus {
    ACTIVE("Aktif"),
    RETURNED("İade Edildi"),
    OVERDUE("Gecikmiş");

    private final String label;

    LoanStatus(String label) {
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
