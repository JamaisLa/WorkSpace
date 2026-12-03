package com.workspace.controller;

import com.workspace.service.ReservationFeedbackService;
import com.workspace.service.FeedbackJournalService;
import com.workspace.service.FeedbackJournalService.Entry;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

@Controller
public class ReservationFeedbackController {
    private static final DateTimeFormatter Date = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final ReservationFeedbackService feedbacks;

    private final FeedbackJournalService feedbackJournal;

    public ReservationFeedbackController(ReservationFeedbackService feedbacks, FeedbackJournalService feedbackJournal) {
        this.feedbacks = feedbacks;
        this.feedbackJournal = feedbackJournal;
    }

    @PostMapping("/reservations/{id:[0-9]+}/retour")
    public String submit(@PathVariable Long id, Authentication authentication, @RequestParam Integer rating,
                            @RequestParam(defaultValue = "") String comment,
                            @RequestParam(defaultValue = "") String issueReport, RedirectAttributes redirect) {
        feedbacks.submit(id, authentication.getName(), rating, comment, issueReport);
        redirect.addFlashAttribute("feedbackMessage", "Votre retour a été enregistré.");
        return "redirect:/reservations/" + id;
    }

    @PostMapping("/reservations/{id:[0-9]+}/retour/ignorer")
    public String ignore(@PathVariable Long id, Authentication authentication, RedirectAttributes redirect) {
        feedbacks.ignore(id, authentication.getName());
        redirect.addFlashAttribute("feedbackMessage", "Votre choix a été enregistré.");
        return "redirect:/reservations/" + id;
    }

    @GetMapping("/admin/logs")
    public String logs(Model model) {
        model.addAttribute("entries", feedbackJournal.list());
        return "logs";
    }

    @GetMapping("/admin/logs/export")
    public ResponseEntity<byte[]> export() {
        StringBuilder journal = new StringBuilder("WorkSpace — Retours de réservation\n");
        for (Entry entry : feedbackJournal.list()) {
            var feedback = entry.feedback();
            journal.append("\nRéservation #").append(entry.id()).append('\n');
            addLine(journal, "Objet", entry.subject());
            addLine(journal, "Organisateur", entry.organizer());
            addLine(journal, "Salle", entry.room());
            addLine(journal, "Équipements", entry.equipment());
            addLine(journal, "Fin du créneau", Date.format(entry.end()));
            addLine(journal, "Statut", feedback.status());
        if (entry.archived()) {
                addLine(journal, "Réservation", "Supprimée");
            }
            if (feedback.decisionDate() != null) {
                addLine(journal, "Date de décision", Date.format(feedback.decisionDate()));
            }
            if (feedback.rating() != null) {
                addLine(journal, "Satisfaction", feedback.rating() + "/5");
                addLine(journal, "Commentaire", feedback.comment());
                addLine(journal, "Signalement", feedback.issueReport());
            }
        }
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"retours-reservations.log\"")
                .cacheControl(CacheControl.noStore())
                .body(journal.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void addLine(StringBuilder journal, String label, String value) {
        journal.append(label).append(" : ")
                .append(value.replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]", " ")).append('\n');
    }
}
