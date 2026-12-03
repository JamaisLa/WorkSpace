package com.workspace.service;

import com.workspace.model.Reservation;
import com.workspace.model.ReservationFeedback;
import com.workspace.repository.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class ReservationFeedbackService {
    private final ReservationRepository reservations;
    private final ReservationService scheduleService;

    public ReservationFeedbackService(ReservationRepository reservations, ReservationService scheduleService) {
        this.reservations = reservations;
        this.scheduleService = scheduleService;
    }

    public Feedback view(Long id, String organizer) {
        Reservation reservation = reservations.findByIdAndEmployeeLoginIdentifierIgnoreCase(id, organizer)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        return Feedback.de(reservation.getFeedback());
    }

    @Transactional
    public void submit(Long id, String organizer, Integer rating, String comment, String issueReport) {
        if (rating == null || rating < 1 || rating > 5
                || comment.length() > 2000 || issueReport.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Choisissez une note de 1 à 5 et limitez chaque texte à 2 000 caractères.");
        }
        LocalDateTime now = scheduleService.now();
        feedbackToUpdate(id, organizer, now)
                .submit(rating, comment.strip(), issueReport.strip(), now);
    }

    @Transactional
    public void ignore(Long id, String organizer) {
        LocalDateTime now = scheduleService.now();
        feedbackToUpdate(id, organizer, now).ignore(now);
    }

    private ReservationFeedback feedbackToUpdate(Long id, String organizer, LocalDateTime now) {
        Reservation reservation = reservations.findForUpdateByIdAndEmployeeLoginIdentifierIgnoreCase(id, organizer)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable."));
        if (reservation.getEndDate().isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La réservation est encore à venir ou en cours.");
        }
        ReservationFeedback feedback = reservation.getFeedback();
        if (!feedback.isPending()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le retour a déjà été enregistré.");
        }
        return feedback;
    }

    public record Feedback(String status, boolean pending, Integer rating, String comment, String issueReport,
                         LocalDateTime decisionDate) {
        static Feedback de(ReservationFeedback feedback) {
            return new Feedback(feedback.getStatus().getLabel(), feedback.isPending(), feedback.getRating(),
                    feedback.getComment(), feedback.getIssueReport(), feedback.getDecisionDate());
        }
    }
}
