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
@Table(name = "notification_annulation")
public class NotificationAnnulation {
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

    protected NotificationAnnulation() {
    }

    public NotificationAnnulation(Employe destinataire, String objet, String message, LocalDateTime debut) {
        this.destinataire = destinataire;
        this.objet = objet;
        this.message = message;
        this.debut = debut;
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

    public boolean isLue() {
        return lue;
    }

    public void marquerLue() {
        lue = true;
    }
}
