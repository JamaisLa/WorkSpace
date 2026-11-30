package com.workspace.controller;

import com.workspace.dto.ReservationForm;
import com.workspace.dto.ReservationEquipementForm;
import com.workspace.dto.SalleResume;
import com.workspace.service.ReservationCalendarService;
import com.workspace.service.ReservationService;
import com.workspace.service.SalleService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.core.Authentication;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.Locale;

@Controller
@RequestMapping("/reservations")
public class ReservationController {
    private final ReservationService reservationService;
    private final ReservationCalendarService reservationCalendarService;
    private final SalleService salleService;

    public ReservationController(ReservationService reservationService,
                                 ReservationCalendarService reservationCalendarService,
                                 SalleService salleService) {
        this.reservationService = reservationService;
        this.reservationCalendarService = reservationCalendarService;
        this.salleService = salleService;
    }

    @InitBinder("reservationForm")
    void configurerFormulaire(WebDataBinder binder) {
        binder.setAllowedFields("salleId", "objet", "dateDebut", "dateFin", "nombreParticipants", "equipementIds");
    }

    @InitBinder("reservationEquipementForm")
    void configurerFormulaireEquipement(WebDataBinder binder) {
        binder.setAllowedFields("objet", "dateDebut", "dateFin", "equipementIds");
    }

    @GetMapping
    public String lister(Authentication authentication,
                         @RequestParam(defaultValue = "salles") String type, Model model) {
        boolean equipementsSeuls = "equipements".equals(type);
        model.addAttribute("reservations", equipementsSeuls
                ? reservationService.mesReservationsEquipements(authentication.getName())
                : reservationService.mesReservations(authentication.getName()));
        model.addAttribute("equipementsSeuls", equipementsSeuls);
        return "reservations/list";
    }

    @GetMapping("/equipements")
    public String listerReservationsEquipements(Authentication authentication, Model model) {
        return "redirect:/reservations?type=equipements";
    }

    @GetMapping("/{id:[0-9]+}")
    public String consulter(@PathVariable Long id, Authentication authentication, Model model) {
        model.addAttribute("reservation", reservationService.consulter(id, authentication.getName()));
        return "reservations/detail";
    }

    @GetMapping(value = "/{id:[0-9]+}/agenda.ics", produces = "text/calendar")
    public ResponseEntity<byte[]> ajouterAgenda(@PathVariable Long id, Authentication authentication) {
        byte[] fichier = reservationCalendarService.generer(id, authentication.getName())
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/calendar;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"reservation-" + id + ".ics\"")
                .cacheControl(CacheControl.noStore())
                .body(fichier);
    }

    @GetMapping("/{id:[0-9]+}/modifier")
    public String modifier(@PathVariable Long id, Authentication authentication, Model model) {
        model.addAttribute("reservationForm", reservationService.preparerModification(id, authentication.getName()));
        model.addAttribute("modification", true);
        model.addAttribute("reservationId", id);
        model.addAttribute("creneauChoisi", false);
        preparerFormulaire(model, reservationService.aujourdHui());
        return "reservations/form";
    }

    @GetMapping("/{id:[0-9]+}/annuler")
    public String confirmerAnnulation(@PathVariable Long id, Authentication authentication, Model model) {
        var reservation = reservationService.consulter(id, authentication.getName());
        if (reservation.historique()) {
            return "redirect:/reservations/" + id;
        }
        model.addAttribute("reservation", reservation);
        model.addAttribute("suppressionHistorique", false);
        return "reservations/cancel";
    }

    @PostMapping("/{id:[0-9]+}/annuler")
    public String annuler(@PathVariable Long id, Authentication authentication, RedirectAttributes redirect) {
        boolean equipementsSeuls = reservationService.consulter(id, authentication.getName()).reservationEquipementSeule();
        reservationService.annuler(id, authentication.getName());
        redirect.addFlashAttribute("success", "La réservation a été annulée.");
        return equipementsSeuls ? "redirect:/reservations?type=equipements" : "redirect:/reservations";
    }

    @GetMapping("/{id:[0-9]+}/supprimer-historique")
    public String confirmerSuppressionHistorique(@PathVariable Long id, Authentication authentication, Model model) {
        var reservation = reservationService.consulter(id, authentication.getName());
        if (!reservation.historique()) {
            return "redirect:/reservations/" + id;
        }
        model.addAttribute("reservation", reservation);
        model.addAttribute("suppressionHistorique", true);
        return "reservations/cancel";
    }

    @PostMapping("/{id:[0-9]+}/supprimer-historique")
    public String supprimerHistorique(@PathVariable Long id, Authentication authentication,
                                      RedirectAttributes redirect) {
        boolean equipementsSeuls = reservationService.consulter(id, authentication.getName()).reservationEquipementSeule();
        reservationService.supprimerHistorique(id, authentication.getName());
        redirect.addFlashAttribute("success", "La réservation a été supprimée de l’historique.");
        return equipementsSeuls ? "redirect:/reservations?type=equipements" : "redirect:/reservations";
    }

    @GetMapping("/nouvelle")
    public String nouvelle() {
        return "redirect:/reservations/disponibilites";
    }

    @GetMapping("/equipements/nouvelle")
    public String nouvelleReservationEquipements(@RequestParam(required = false) Long equipementId, Model model) {
        ReservationEquipementForm form = new ReservationEquipementForm();
        form.setDateDebut(reservationService.maintenant().plusHours(1));
        form.setDateFin(form.getDateDebut().plusHours(1));
        if (equipementId != null && reservationService.equipementsReservables().stream()
                .anyMatch(equipement -> equipement.getId().equals(equipementId))) {
            form.setEquipementIds(Set.of(equipementId));
        }
        model.addAttribute("reservationEquipementForm", form);
        preparerFormulaireEquipements(model);
        return "reservations/equipement-form";
    }

    @PostMapping("/equipements")
    public String reserverEquipements(@Valid @ModelAttribute("reservationEquipementForm") ReservationEquipementForm form,
                                      BindingResult erreurs, Authentication authentication,
                                      Model model, RedirectAttributes redirect) {
        if (!erreurs.hasErrors()) {
            try {
                reservationService.creerReservationEquipements(form, authentication.getName());
                redirect.addFlashAttribute("success", "La réservation des équipements a été enregistrée.");
                return "redirect:/reservations?type=equipements";
            } catch (ResponseStatusException exception) {
                erreurs.reject("reservation.invalid", exception.getReason());
            }
        }
        preparerFormulaireEquipements(model);
        return "reservations/equipement-form";
    }

    @GetMapping("/disponibilites")
    public String disponibilites(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long salleId,
            Model model) {
        LocalDate aujourdHui = reservationService.aujourdHui();
        LocalDate dateAffichee = date == null ? aujourdHui : date;
        if (dateAffichee.isBefore(aujourdHui)) {
            dateAffichee = aujourdHui;
            model.addAttribute("error", "Choisissez aujourd’hui ou une date future.");
        }
        model.addAttribute("date", dateAffichee);
        model.addAttribute("dateLibelle", DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH)
                .format(dateAffichee));
        model.addAttribute("dateMinimum", aujourdHui);
        model.addAttribute("datePrecedente", dateAffichee.minusDays(1));
        model.addAttribute("dateSuivante", dateAffichee.plusDays(1));
        var salles = reservationService.disponibilites(dateAffichee);
        if (salleId != null) {
            Long salleIdRecherche = salleId;
            var salleSelectionnee = salles.stream()
                    .filter(salle -> salle.id().equals(salleIdRecherche)).findFirst();
            if (salleSelectionnee.isPresent()) {
                model.addAttribute("salleSelectionnee", salleSelectionnee.get().nom());
                salles = salles.stream().filter(salle -> salle.id().equals(salleIdRecherche)).toList();
            } else {
                model.addAttribute("error", "Cette salle n’est plus disponible.");
                salleId = null;
            }
        }
        model.addAttribute("salleId", salleId);
        model.addAttribute("salles", salles);
        return "reservations/disponibilites";
    }

    @GetMapping("/nouvelle/formulaire")
    public String formulaire(@RequestParam(required = false) Long salleId,
                             @RequestParam(required = false)
                             @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime dateDebut,
                             @RequestParam(required = false)
                             @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime dateFin,
                             Model model) {
        ReservationForm form = new ReservationForm();
        form.setSalleId(salleId);
        form.setDateDebut(dateDebut);
        form.setDateFin(dateFin == null && dateDebut != null ? dateDebut.plusHours(1) : dateFin);
        model.addAttribute("reservationForm", form);
        model.addAttribute("modification", false);
        preparerFormulaire(model, dateDebut == null ? reservationService.aujourdHui() : dateDebut.toLocalDate());
        preparerCreneauChoisi(model, salleId, dateDebut, form.getDateFin());
        return "reservations/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute ReservationForm reservationForm, BindingResult erreurs,
                        Authentication authentication, Model model, RedirectAttributes redirect) {
        if (!erreurs.hasErrors()) {
            try {
                reservationService.creer(reservationForm, authentication.getName());
                redirect.addFlashAttribute("success", "La réservation a été enregistrée.");
                return "redirect:/reservations";
            } catch (ResponseStatusException exception) {
                erreurs.reject("reservation.invalid", exception.getReason());
            }
        }
        LocalDate dateRetour = reservationForm.getDateDebut() == null
                ? reservationService.aujourdHui() : reservationForm.getDateDebut().toLocalDate();
        preparerFormulaire(model, dateRetour);
        preparerCreneauChoisi(model, reservationForm.getSalleId(), reservationForm.getDateDebut(), reservationForm.getDateFin());
        model.addAttribute("modification", false);
        return "reservations/form";
    }

    @PostMapping("/{id:[0-9]+}/modifier")
    public String enregistrerModification(@PathVariable Long id,
                                          @Valid @ModelAttribute ReservationForm reservationForm,
                                          BindingResult erreurs, Authentication authentication,
                                          Model model, RedirectAttributes redirect) {
        if (!erreurs.hasErrors()) {
            try {
                reservationService.modifier(id, reservationForm, authentication.getName());
                redirect.addFlashAttribute("success", "La réservation a été modifiée.");
                return "redirect:/reservations";
            } catch (ResponseStatusException exception) {
                erreurs.reject("reservation.invalid", exception.getReason());
            }
        }
        LocalDate dateRetour = reservationForm.getDateDebut() == null
                ? reservationService.aujourdHui() : reservationForm.getDateDebut().toLocalDate();
        preparerFormulaire(model, dateRetour);
        model.addAttribute("modification", true);
        model.addAttribute("reservationId", id);
        model.addAttribute("creneauChoisi", false);
        return "reservations/form";
    }

    private void preparerFormulaire(Model model, LocalDate dateRetour) {
        model.addAttribute("salles", salleService.rechercher("", 0));
        model.addAttribute("equipements", reservationService.equipementsReservables());
        model.addAttribute("dateMinimum", reservationService.aujourdHui());
        model.addAttribute("dateHeureMinimum", reservationService.maintenant()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        model.addAttribute("dateRetour", dateRetour);
    }

    private void preparerFormulaireEquipements(Model model) {
        model.addAttribute("equipements", reservationService.equipementsReservables());
        model.addAttribute("dateHeureMinimum", reservationService.maintenant()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
    }

    private void preparerCreneauChoisi(Model model, Long salleId, LocalDateTime dateDebut, LocalDateTime dateFin) {
        SalleResume salle = salleId == null ? null : salleService.rechercher("", 0).stream()
                .filter(candidate -> candidate.id().equals(salleId))
                .findFirst().orElse(null);
        boolean choisi = salle != null && dateDebut != null && dateFin != null && dateFin.isAfter(dateDebut);
        model.addAttribute("creneauChoisi", choisi);
        if (choisi) {
            DateTimeFormatter format = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy 'à' HH:mm", Locale.FRENCH);
            model.addAttribute("salleChoisie", salle);
            model.addAttribute("debutChoisi", format.format(dateDebut));
            model.addAttribute("finChoisie", format.format(dateFin));
        }
    }
}
