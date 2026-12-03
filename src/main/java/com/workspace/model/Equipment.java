package com.workspace.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity(name = "Equipment")
@Table(name = "equipement")
public class Equipment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(name = "nom", nullable = false, length = 100)
    private String name;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, unique = true, length = 100)
    private String reference;

    @NotNull
    @jakarta.persistence.Convert(converter = EquipmentStatusConverter.class)
    @Column(name = "etat", nullable = false, length = 20)
    private EquipmentStatus status = EquipmentStatus.AVAILABLE;

    @NotNull
    @jakarta.persistence.Convert(converter = EquipmentMobilityConverter.class)
    @Column(name = "mobilite", nullable = false, length = 20)
    private EquipmentMobility mobility;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "type_equipement_id", nullable = false)
    private EquipmentType equipmentType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salle_id")
    private Room room;

    protected Equipment() {
    }

    public Equipment(String name, String reference, EquipmentMobility mobility,
                      EquipmentType equipmentType, Room room) {
        this.name = name;
        this.reference = reference;
        this.mobility = mobility;
        this.equipmentType = equipmentType;
        this.room = room;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public EquipmentStatus getStatus() {
        return status;
    }

    public void setStatus(EquipmentStatus status) {
        this.status = status;
    }

    public EquipmentMobility getMobility() {
        return mobility;
    }

    public void setMobility(EquipmentMobility mobility) {
        this.mobility = mobility;
    }

    public EquipmentType getEquipmentType() {
        return equipmentType;
    }

    public void setEquipmentType(EquipmentType equipmentType) {
        this.equipmentType = equipmentType;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }
}
