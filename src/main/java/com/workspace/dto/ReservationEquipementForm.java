package com.workspace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

public class ReservationEquipementForm {
    @NotBlank(message = "Renseignez l’objet de la réservation.")
    @Size(max = 200, message = "L’objet ne peut pas dépasser 200 caractères.")
    private String objet;

    @NotNull(message = "Renseignez le début de la réservation.")
    private LocalDateTime dateDebut;

    @NotNull(message = "Renseignez la fin de la réservation.")
    private LocalDateTime dateFin;

    @NotEmpty(message = "Sélectionnez au moins un équipement.")
    private Set<@NotNull @Positive Long> equipementIds = new LinkedHashSet<>();

    public String getObjet() { return objet; }
    public void setObjet(String objet) { this.objet = objet == null ? null : objet.strip(); }
    public LocalDateTime getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDateTime dateDebut) { this.dateDebut = dateDebut; }
    public LocalDateTime getDateFin() { return dateFin; }
    public void setDateFin(LocalDateTime dateFin) { this.dateFin = dateFin; }
    public Set<Long> getEquipementIds() { return equipementIds; }
    public void setEquipementIds(Set<Long> equipementIds) {
        this.equipementIds = equipementIds == null ? new LinkedHashSet<>() : new LinkedHashSet<>(equipementIds);
    }
}
