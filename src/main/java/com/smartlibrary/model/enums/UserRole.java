package com.smartlibrary.model.enums;

public enum UserRole {
    MEMBER("Üye"),
    ADMIN("Yönetici");

    private final String label;

    UserRole(String label) {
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
