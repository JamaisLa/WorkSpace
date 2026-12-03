package com.workspace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

public class EquipmentReservationForm {
    @NotBlank(message = "Renseignez l’objet de la réservation.")
    @Size(max = 200, message = "L’objet ne peut pas dépasser 200 caractères.")
    private String subject;

    @NotNull(message = "Renseignez le début de la réservation.")
    private LocalDateTime startDate;

    @NotNull(message = "Renseignez la fin de la réservation.")
    private LocalDateTime endDate;

    @NotEmpty(message = "Sélectionnez au moins un équipement.")
    private Set<@NotNull @Positive Long> equipmentIds = new LinkedHashSet<>();

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject == null ? null : subject.strip(); }
    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) { this.startDate = startDate; }
    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) { this.endDate = endDate; }
    public Set<Long> getEquipmentIds() { return equipmentIds; }
    public void setEquipmentIds(Set<Long> equipmentIds) {
        this.equipmentIds = equipmentIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(equipmentIds);
    }
}
