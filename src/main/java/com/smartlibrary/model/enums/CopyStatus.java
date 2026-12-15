package com.smartlibrary.model.enums;

public enum CopyStatus {
    AVAILABLE("Müsait"),
    LOANED("Ödünçte"),
    RESERVED("Rezerve"),
    MAINTENANCE("Bakımda"),
    LOST("Kayıp");

    private final String label;

    CopyStatus(String label) {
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
