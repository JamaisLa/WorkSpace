package com.workspace.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity(name = "ReservationFeedback")
@Table(name = "retour_reservation")
public class ReservationFeedback {
    public enum Status {
        PENDING("En attente"),
        SUBMITTED("Retour soumis"),
        NO_FEEDBACK("Sans retour");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    @Id
    @Column(name = "reservation_id")
    private Long id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @jakarta.persistence.Convert(converter = ReservationFeedbackStatusConverter.class)
    @Column(name = "statut", nullable = false)
    private Status status = Status.PENDING;

    @Column(name = "note")
    private Integer rating;

    @Column(name = "commentaire", length = 2000)
    private String comment;

    @Column(name = "signalement", length = 2000)
    private String issueReport;

    @Column(name = "date_decision")
    private LocalDateTime decisionDate;

    protected ReservationFeedback() {
    }

    ReservationFeedback(Reservation reservation) {
        this.reservation = reservation;
    }

    public Status getStatus() {
        return status;
    }

    public boolean isPending() {
        return status == Status.PENDING;
    }

    public Integer getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public String getIssueReport() {
        return issueReport;
    }

    public LocalDateTime getDecisionDate() {
        return decisionDate;
    }

    public void submit(int rating, String comment, String issueReport, LocalDateTime date) {
        this.rating = rating;
        this.comment = comment;
        this.issueReport = issueReport;
        this.decisionDate = date;
        this.status = Status.SUBMITTED;
    }

    public void ignore(LocalDateTime date) {
        this.decisionDate = date;
        this.status = Status.NO_FEEDBACK;
    }
}
