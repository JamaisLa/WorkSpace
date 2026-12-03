package com.workspace.model;

public enum EquipmentMobility {
    FIXED("Fixe"),
    MOBILE("Mobile");

    private final String label;

    EquipmentMobility(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
