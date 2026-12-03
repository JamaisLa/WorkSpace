package com.workspace.controller;

import com.workspace.dto.RoomForm;
import com.workspace.service.ReservationService;
import com.workspace.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/salles")
public class RoomController {

    private final RoomService roomService;
    private final ReservationService reservationService;

    public RoomController(RoomService roomService, ReservationService reservationService) {
        this.roomService = roomService;
        this.reservationService = reservationService;
    }

    @InitBinder("roomForm")
    void configureForm(WebDataBinder binder) {
        binder.setAllowedFields("name", "capacity", "location");
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                         @RequestParam(name = "capaciteMin", defaultValue = "0") int minimumCapacity, Model model) {
        model.addAttribute("rooms", roomService.search(q, minimumCapacity));
        model.addAttribute("statistics", roomService.statistics(reservationService.now()));
        model.addAttribute("q", q.strip());
        model.addAttribute("minimumCapacity", Math.max(0, minimumCapacity));
        return "salles/list";
    }

    @GetMapping("/nouveau")
    public String newForm(Model model) {
        model.addAttribute("roomForm", new RoomForm());
        prepareForm(model, null);
        return "salles/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute RoomForm roomForm, BindingResult errors,
                        Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            prepareForm(model, null);
            return "salles/form";
        }
        Long id = roomService.create(roomForm);
        redirect.addFlashAttribute("success", "La salle a été créée.");
        return "redirect:/salles/" + id;
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("room", roomService.view(id));
        return "salles/detail";
    }

    @GetMapping("/{id}/modifier")
    public String update(@PathVariable Long id, Model model) {
        model.addAttribute("roomForm", roomService.prepareModification(id));
        prepareForm(model, id);
        return "salles/form";
    }

    @PostMapping("/{id}")
    public String saveChanges(@PathVariable Long id, @Valid @ModelAttribute RoomForm roomForm,
                                         BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            roomService.view(id);
            prepareForm(model, id);
            return "salles/form";
        }
        try {
            roomService.update(id, roomForm);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.CONFLICT) {
                throw exception;
            }
            errors.rejectValue("capacity", "room.capacity.reservations", exception.getReason());
            prepareForm(model, id);
            return "salles/form";
        }
        redirect.addFlashAttribute("success", "Les modifications ont été enregistrées.");
        return "redirect:/salles/" + id;
    }

    @GetMapping("/{id}/supprimer")
    public String confirmDeletion(@PathVariable Long id, Model model) {
        model.addAttribute("room", roomService.view(id));
        model.addAttribute("reservationCount", roomService.reservationCount(id));
        model.addAttribute("equipmentCount", roomService.equipmentCount(id));
        var equipmentToReassign = roomService.equipmentToReassign(id);
        model.addAttribute("equipmentToReassign", equipmentToReassign);
        if (!equipmentToReassign.isEmpty()) {
            model.addAttribute("destinations", roomService.search("", 0).stream()
                    .filter(room -> !id.equals(room.id()))
                    .toList());
        }
        return "salles/delete";
    }

    @PostMapping("/{id}/supprimer/reaffecter")
    public String reassignBeforeDeletion(@PathVariable Long id, @RequestParam(name = "equipementId") Long equipmentId,
                                            @RequestParam Long destinationId, RedirectAttributes redirect) {
        try {
            roomService.reassignBeforeDeletion(id, equipmentId, destinationId);
            redirect.addFlashAttribute("success", "L’équipement a été réaffecté.");
        } catch (ResponseStatusException exception) {
            redirect.addFlashAttribute("error", exception.getReason());
        }
        return "redirect:/salles/" + id + "/supprimer";
    }

    @PostMapping("/{id}/supprimer")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            long affectedReservations = roomService.delete(id);
            String message = affectedReservations == 1
                    ? "La salle a été supprimée et retirée de la réservation associée, qui a été conservée."
                    : affectedReservations > 1
                    ? "La salle a été supprimée et retirée de " + affectedReservations + " réservations, qui ont été conservées."
                    : "La salle a été supprimée.";
            redirect.addFlashAttribute("success", message
                    + " Les équipements liés sont conservés dans l’inventaire sans salle associée.");
            return "redirect:/salles";
        } catch (ResponseStatusException exception) {
            redirect.addFlashAttribute("error", exception.getReason());
        } catch (DataIntegrityViolationException exception) {
            redirect.addFlashAttribute("error",
                    "La suppression a échoué à cause d’un lien encore utilisé. Aucune donnée n’a été supprimée.");
        }
        return "redirect:/salles/" + id + "/supprimer";
    }

    private void prepareForm(Model model, Long id) {
        model.addAttribute("roomId", id);
        model.addAttribute("editing", id != null);
    }
}
