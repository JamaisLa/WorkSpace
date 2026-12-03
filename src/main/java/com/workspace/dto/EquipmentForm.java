package com.workspace.dto;

import java.util.Locale;

import com.workspace.model.EquipmentMobility;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class EquipmentForm {
    @NotBlank(message = "Renseignez le nom de l’équipement.")
    @Size(max = 100, message = "Le nom ne peut pas dépasser 100 caractères.")
    private String name;

    @NotBlank(message = "Renseignez une référence unique.")
    @Size(max = 100, message = "La référence ne peut pas dépasser 100 caractères.")
    private String reference;

    @NotNull(message = "Choisissez une catégorie.")
    @Positive(message = "Choisissez une catégorie valide.")
    private Long equipmentTypeId;

    @NotNull(message = "Choisissez si l’équipement est fixe ou mobile.")
    private EquipmentMobility mobility;

    @Positive(message = "Choisissez une salle valide.")
    private Long roomId;

    @AssertTrue(message = "Un équipement fixe doit être rattaché à une salle.")
    public boolean isRoomValid() {
        return mobility != EquipmentMobility.FIXED || roomId != null;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? null : name.strip(); }
    public String getReference() { return reference; }
    public void setReference(String reference) {
        this.reference = reference == null ? null : reference.strip().toUpperCase(Locale.ROOT);
    }
    public Long getEquipmentTypeId() { return equipmentTypeId; }
    public void setEquipmentTypeId(Long equipmentTypeId) { this.equipmentTypeId = equipmentTypeId; }
    public EquipmentMobility getMobility() { return mobility; }
    public void setMobility(EquipmentMobility mobility) { this.mobility = mobility; }
    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
}
