package com.smartlibrary.model.enums;

public enum WorkspaceStatus {
    ACTIVE("Aktif"),
    MAINTENANCE("Bakımda");

    private final String label;

    WorkspaceStatus(String label) {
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
