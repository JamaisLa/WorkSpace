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

@Entity(name = "ReservationNotification")
@Table(name = "notifications")
public class ReservationNotification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destinataire_id", nullable = false)
    private Employee recipient;

    @Column(name = "objet", nullable = false, length = 200)
    private String subject;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(name = "debut", nullable = false)
    private LocalDateTime start;

    @Column(name = "lue", nullable = false)
    private boolean read;

    // A null value represents a cancellation recorded before update notifications were introduced.
    @Column(name = "modification")
    private Boolean update;

    protected ReservationNotification() {
    }

    public ReservationNotification(Employee recipient, String subject, String message, LocalDateTime start,
                                   boolean update) {
        this.recipient = recipient;
        this.subject = subject;
        this.message = message;
        this.start = start;
        this.update = update;
    }

    public Long getId() {
        return id;
    }

    public String getSubject() {
        return subject;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public boolean isUpdate() {
        return Boolean.TRUE.equals(update);
    }

    public boolean isRead() {
        return read;
    }

    public void markAsRead() {
        read = true;
    }
}
