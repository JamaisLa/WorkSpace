package com.workspace.model;

public enum EquipmentStatus {
    AVAILABLE("Disponible"),
    ASSIGNED("Affecté"),
    MAINTENANCE("En maintenance");

    private final String label;

    EquipmentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
