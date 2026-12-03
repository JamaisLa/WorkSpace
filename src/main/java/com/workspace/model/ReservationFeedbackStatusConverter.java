package com.workspace.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ReservationFeedbackStatusConverter
        implements AttributeConverter<ReservationFeedback.Status, String> {
    @Override
    public String convertToDatabaseColumn(ReservationFeedback.Status status) {
        return status == null ? null : switch (status) {
            case PENDING -> "EN_ATTENTE";
            case SUBMITTED -> "SOUMIS";
            case NO_FEEDBACK -> "SANS_RETOUR";
        };
    }

    @Override
    public ReservationFeedback.Status convertToEntityAttribute(String value) {
        return value == null ? null : switch (value) {
            case "EN_ATTENTE" -> ReservationFeedback.Status.PENDING;
            case "SOUMIS" -> ReservationFeedback.Status.SUBMITTED;
            case "SANS_RETOUR" -> ReservationFeedback.Status.NO_FEEDBACK;
            default -> throw new IllegalArgumentException("Unknown reservation feedback status: " + value);
        };
    }
}
