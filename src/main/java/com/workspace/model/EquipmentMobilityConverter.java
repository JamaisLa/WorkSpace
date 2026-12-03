package com.workspace.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class EquipmentMobilityConverter implements AttributeConverter<EquipmentMobility, String> {
    @Override
    public String convertToDatabaseColumn(EquipmentMobility mobility) {
        return mobility == null ? null : switch (mobility) {
            case FIXED -> "FIXE";
            case MOBILE -> "MOBILE";
        };
    }

    @Override
    public EquipmentMobility convertToEntityAttribute(String value) {
        return value == null ? null : switch (value) {
            case "FIXE" -> EquipmentMobility.FIXED;
            case "MOBILE" -> EquipmentMobility.MOBILE;
            default -> throw new IllegalArgumentException("Unknown equipment mobility: " + value);
        };
    }
}
