package com.smartlibrary.model;

import com.smartlibrary.model.enums.WorkspaceStatus;
import com.smartlibrary.model.enums.WorkspaceType;

public class Workspace {
    private long id;
    private String code;
    private String name;
    private WorkspaceType type;
    private String floor;
    private int capacity;
    private boolean hasPowerOutlet;
    private boolean hasWhiteboard;
    private WorkspaceStatus status;
    private String description;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public WorkspaceType getType() {
        return type;
    }

    public void setType(WorkspaceType type) {
        this.type = type;
    }

    public String getFloor() {
        return floor;
    }

    public void setFloor(String floor) {
        this.floor = floor;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public boolean isHasPowerOutlet() {
        return hasPowerOutlet;
    }

    public void setHasPowerOutlet(boolean hasPowerOutlet) {
        this.hasPowerOutlet = hasPowerOutlet;
    }

    public boolean isHasWhiteboard() {
        return hasWhiteboard;
    }

    public void setHasWhiteboard(boolean hasWhiteboard) {
        this.hasWhiteboard = hasWhiteboard;
    }

    public WorkspaceStatus getStatus() {
        return status;
    }

    public void setStatus(WorkspaceStatus status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
