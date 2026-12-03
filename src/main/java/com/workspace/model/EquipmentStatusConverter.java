package com.workspace.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class EquipmentStatusConverter implements AttributeConverter<EquipmentStatus, String> {
    @Override
    public String convertToDatabaseColumn(EquipmentStatus status) {
        return status == null ? null : switch (status) {
            case AVAILABLE -> "DISPONIBLE";
            case ASSIGNED -> "AFFECTE";
            case MAINTENANCE -> "MAINTENANCE";
        };
    }

    @Override
    public EquipmentStatus convertToEntityAttribute(String value) {
        return value == null ? null : switch (value) {
            case "DISPONIBLE" -> EquipmentStatus.AVAILABLE;
            case "AFFECTE" -> EquipmentStatus.ASSIGNED;
            case "MAINTENANCE" -> EquipmentStatus.MAINTENANCE;
            default -> throw new IllegalArgumentException("Unknown equipment status: " + value);
        };
    }
}
