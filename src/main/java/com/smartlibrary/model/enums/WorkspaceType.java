package com.smartlibrary.model.enums;

public enum WorkspaceType {
    POWER_DESK("Prizli Masa"),
    QUIET_DESK("Sessiz Masa"),
    GROUP_ROOM("Grup Odası");

    private final String label;

    WorkspaceType(String label) {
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
