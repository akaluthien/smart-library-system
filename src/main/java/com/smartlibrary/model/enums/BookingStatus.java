package com.smartlibrary.model.enums;

public enum BookingStatus {
    BOOKED("Rezerve"),
    CHECKED_IN("Check-in Yapıldı"),
    COMPLETED("Tamamlandı"),
    CANCELLED("İptal Edildi"),
    NO_SHOW("Gelmedi");

    private final String label;

    BookingStatus(String label) {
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
