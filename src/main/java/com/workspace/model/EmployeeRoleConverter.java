package com.workspace.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class EmployeeRoleConverter implements AttributeConverter<EmployeeRole, String> {
    @Override
    public String convertToDatabaseColumn(EmployeeRole role) {
        return role == null ? null : switch (role) {
            case EMPLOYEE -> "EMPLOYE";
            case ADMIN -> "ADMIN";
        };
    }

    @Override
    public EmployeeRole convertToEntityAttribute(String value) {
        return value == null ? null : switch (value) {
            case "EMPLOYE" -> EmployeeRole.EMPLOYEE;
            case "ADMIN" -> EmployeeRole.ADMIN;
            default -> throw new IllegalArgumentException("Unknown employee role: " + value);
        };
    }
}
