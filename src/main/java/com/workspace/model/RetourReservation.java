package com.workspace.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "retour_reservation")
public class RetourReservation {
    public enum Statut {
        EN_ATTENTE("En attente"),
        SOUMIS("Retour soumis"),
        SANS_RETOUR("Sans retour");

        private final String libelle;

        Statut(String libelle) {
            this.libelle = libelle;
        }

        public String getLibelle() {
            return libelle;
        }
    }

    @Id
    @Column(name = "reservation_id")
    private Long id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut = Statut.EN_ATTENTE;

    private Integer note;

    @Column(length = 2000)
    private String commentaire;

    @Column(length = 2000)
    private String signalement;

    private LocalDateTime dateDecision;

    protected RetourReservation() {
    }

    RetourReservation(Reservation reservation) {
        this.reservation = reservation;
    }

    public Statut getStatut() {
        return statut;
    }

    public boolean isEnAttente() {
        return statut == Statut.EN_ATTENTE;
    }

    public Integer getNote() {
        return note;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public String getSignalement() {
        return signalement;
    }

    public LocalDateTime getDateDecision() {
        return dateDecision;
    }

    public void soumettre(int note, String commentaire, String signalement, LocalDateTime date) {
        this.note = note;
        this.commentaire = commentaire;
        this.signalement = signalement;
        this.dateDecision = date;
        this.statut = Statut.SOUMIS;
    }

    public void ignorer(LocalDateTime date) {
        this.dateDecision = date;
        this.statut = Statut.SANS_RETOUR;
    }
}
