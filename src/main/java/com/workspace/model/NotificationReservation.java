package com.workspace.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
public class NotificationReservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destinataire_id", nullable = false)
    private Employe destinataire;

    @Column(nullable = false, length = 200)
    private String objet;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(nullable = false)
    private LocalDateTime debut;

    @Column(nullable = false)
    private boolean lue;

    // Une valeur nulle correspond à une annulation enregistrée avant l’ajout des notifications de modification.
    private Boolean modification;

    protected NotificationReservation() {
    }

    public NotificationReservation(Employe destinataire, String objet, String message, LocalDateTime debut,
                                   boolean modification) {
        this.destinataire = destinataire;
        this.objet = objet;
        this.message = message;
        this.debut = debut;
        this.modification = modification;
    }

    public Long getId() {
        return id;
    }

    public String getObjet() {
        return objet;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getDebut() {
        return debut;
    }

    public boolean isModification() {
        return Boolean.TRUE.equals(modification);
    }

    public boolean isLue() {
        return lue;
    }

    public void marquerLue() {
        lue = true;
    }
}
