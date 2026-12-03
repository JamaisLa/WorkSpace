package com.workspace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.Set;

public class EquipmentReservationForm {
    @NotBlank(message = "Renseignez l’objet de la réservation.")
    @Size(max = 200, message = "L’objet ne peut pas dépasser 200 caractères.")
    private String subject;

    @NotNull(message = "Renseignez le début de la réservation.")
    private LocalDateTime startDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDay;
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime startTime;

    @NotNull(message = "Renseignez la fin de la réservation.")
    private LocalDateTime endDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDay;
    @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
    private LocalTime endTime;

    @NotEmpty(message = "Sélectionnez au moins un équipement.")
    private Set<@NotNull @Positive Long> equipmentIds = new LinkedHashSet<>();

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject == null ? null : subject.strip(); }
    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) {
        this.startDate = startDate;
        this.startDay = startDate == null ? null : startDate.toLocalDate();
        this.startTime = startDate == null ? null : startDate.toLocalTime();
    }
    public LocalDate getStartDay() { return startDay; }
    public void setStartDay(LocalDate startDay) {
        this.startDay = startDay;
        this.startDate = startDay == null || startTime == null ? null : LocalDateTime.of(startDay, startTime);
    }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
        this.startDate = startDay == null || startTime == null ? null : LocalDateTime.of(startDay, startTime);
    }
    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) {
        this.endDate = endDate;
        this.endDay = endDate == null ? null : endDate.toLocalDate();
        this.endTime = endDate == null ? null : endDate.toLocalTime();
    }
    public LocalDate getEndDay() { return endDay; }
    public void setEndDay(LocalDate endDay) {
        this.endDay = endDay;
        this.endDate = endDay == null || endTime == null ? null : LocalDateTime.of(endDay, endTime);
    }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
        this.endDate = endDay == null || endTime == null ? null : LocalDateTime.of(endDay, endTime);
    }
    public Set<Long> getEquipmentIds() { return equipmentIds; }
    public void setEquipmentIds(Set<Long> equipmentIds) {
        this.equipmentIds = equipmentIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(equipmentIds);
    }
}
