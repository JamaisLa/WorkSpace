package com.workspace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

public class ReservationForm {
    @NotEmpty(message = "Choisissez au moins une salle.")
    private Set<@NotNull @Positive Long> roomIds = new LinkedHashSet<>();

    @NotBlank(message = "Renseignez l’objet de la réservation.")
    @Size(max = 200, message = "L’objet ne peut pas dépasser 200 caractères.")
    private String subject;

    @NotNull(message = "Renseignez le début de la réservation.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startDate;

    @NotNull(message = "Renseignez la fin de la réservation.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endDate;

    @NotNull(message = "Renseignez le nombre de participants.")
    @Positive(message = "Le nombre de participants doit être positif.")
    private Integer participantCount;

    private Set<@NotNull @Positive Long> equipmentIds = new LinkedHashSet<>();

    private Set<@NotNull @Positive Long> participantIds = new LinkedHashSet<>();

    public Set<Long> getParticipantIds() { return participantIds; }
    public void setParticipantIds(Set<Long> participantIds) {
        this.participantIds = participantIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(participantIds);
    }

    public Set<Long> getRoomIds() { return roomIds; }
    public void setRoomIds(Set<Long> roomIds) { this.roomIds = roomIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(roomIds); }
    public Long getRoomId() { return roomIds.stream().findFirst().orElse(null); }
    public void setRoomId(Long roomId) { this.roomIds = roomId == null ? new LinkedHashSet<>() : new LinkedHashSet<>(Set.of(roomId)); }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject == null ? null : subject.strip(); }
    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) { this.startDate = startDate; }
    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) { this.endDate = endDate; }
    public Integer getParticipantCount() { return participantCount; }
    public void setParticipantCount(Integer participantCount) { this.participantCount = participantCount; }
    public Set<Long> getEquipmentIds() { return equipmentIds; }
    public void setEquipmentIds(Set<Long> equipmentIds) {
        this.equipmentIds = equipmentIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(equipmentIds);
    }
}
