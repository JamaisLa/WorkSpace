package com.workspace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class RoomForm {

    @NotBlank(message = "Renseignez le nom de la salle.")
    @Size(max = 100, message = "Le nom ne peut pas dépasser 100 caractères.")
    private String name;

    @NotNull(message = "Renseignez la capacité de la salle.")
    @Positive(message = "La capacité doit être d'au moins une personne.")
    private Integer capacity;

    @NotBlank(message = "Renseignez la localisation de la salle.")
    @Size(max = 200, message = "La localisation ne peut pas dépasser 200 caractères.")
    private String location;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null ? null : name.strip();
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location == null ? null : location.strip();
    }
}
