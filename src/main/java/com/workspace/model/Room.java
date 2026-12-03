package com.workspace.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity(name = "Room")
@Table(name = "salle")
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "nom", nullable = false, length = 100)
    private String name;

    @Positive
    @Column(name = "capacite", nullable = false)
    private int capacity;

    @NotBlank
    @Column(name = "localisation", nullable = false, length = 200)
    private String location;

    protected Room() {
    }

    public Room(String name, int capacity, String location) {
        this.name = name;
        this.capacity = capacity;
        this.location = location;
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

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
