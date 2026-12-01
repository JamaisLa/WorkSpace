package com.workspace.controller;

import com.workspace.service.RetourReservationService;
import com.workspace.service.JournalRetoursService;
import com.workspace.service.JournalRetoursService.Entree;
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
public class RetourReservationController {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final RetourReservationService retours;

    private final JournalRetoursService journalRetours;

    public RetourReservationController(RetourReservationService retours, JournalRetoursService journalRetours) {
        this.retours = retours;
        this.journalRetours = journalRetours;
    }

    @PostMapping("/reservations/{id:[0-9]+}/retour")
    public String soumettre(@PathVariable Long id, Authentication authentication, @RequestParam Integer note,
                            @RequestParam(defaultValue = "") String commentaire,
                            @RequestParam(defaultValue = "") String signalement, RedirectAttributes redirect) {
        retours.soumettre(id, authentication.getName(), note, commentaire, signalement);
        redirect.addFlashAttribute("messageRetour", "Votre retour a été enregistré.");
        return "redirect:/reservations/" + id;
    }

    @PostMapping("/reservations/{id:[0-9]+}/retour/ignorer")
    public String ignorer(@PathVariable Long id, Authentication authentication, RedirectAttributes redirect) {
        retours.ignorer(id, authentication.getName());
        redirect.addFlashAttribute("messageRetour", "Votre choix a été enregistré.");
        return "redirect:/reservations/" + id;
    }

    @GetMapping("/admin/logs")
    public String logs(Model model) {
        model.addAttribute("entrees", journalRetours.lister());
        return "logs";
    }

    @GetMapping("/admin/logs/export")
    public ResponseEntity<byte[]> exporter() {
        StringBuilder journal = new StringBuilder("WorkSpace — Retours de réservation\n");
        for (Entree entree : journalRetours.lister()) {
            var retour = entree.retour();
            journal.append("\nRéservation #").append(entree.id()).append('\n');
            ligne(journal, "Objet", entree.objet());
            ligne(journal, "Organisateur", entree.organisateur());
            ligne(journal, "Salle", entree.salle());
            ligne(journal, "Équipements", entree.equipements());
            ligne(journal, "Fin du créneau", DATE.format(entree.fin()));
            ligne(journal, "Statut", retour.statut());
            if (entree.archivee()) {
                ligne(journal, "Réservation", "Supprimée");
            }
            if (retour.dateDecision() != null) {
                ligne(journal, "Date de décision", DATE.format(retour.dateDecision()));
            }
            if (retour.note() != null) {
                ligne(journal, "Satisfaction", retour.note() + "/5");
                ligne(journal, "Commentaire", retour.commentaire());
                ligne(journal, "Signalement", retour.signalement());
            }
        }
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"retours-reservations.log\"")
                .cacheControl(CacheControl.noStore())
                .body(journal.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void ligne(StringBuilder journal, String libelle, String valeur) {
        journal.append(libelle).append(" : ")
                .append(valeur.replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]", " ")).append('\n');
    }
}
