package com.workspace.controller;

import com.workspace.dto.AssignmentForm;
import com.workspace.dto.EquipmentForm;
import com.workspace.dto.EquipmentSummary;
import com.workspace.model.EquipmentStatus;
import com.workspace.model.EquipmentMobility;
import com.workspace.service.EquipmentService;
import com.workspace.service.RoomService;
import com.workspace.service.EquipmentTypeService;
import jakarta.validation.Valid;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/equipements")
public class EquipmentController {
    private final EquipmentService equipmentService;
    private final EquipmentTypeService equipmentTypeService;
    private final RoomService roomService;

    public EquipmentController(EquipmentService equipmentService,
                                EquipmentTypeService equipmentTypeService,
                                RoomService roomService) {
        this.equipmentService = equipmentService;
        this.equipmentTypeService = equipmentTypeService;
        this.roomService = roomService;
    }

    @InitBinder("equipmentForm")
    void configureEquipment(WebDataBinder binder) {
        binder.setAllowedFields("name", "reference", "equipmentTypeId", "mobility", "roomId");
    }

    @InitBinder("assignmentForm")
    void configureAssignment(WebDataBinder binder) {
        binder.setAllowedFields("roomId");
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                         @RequestParam(name = "etat", required = false) EquipmentStatus status, Model model) {
        model.addAttribute("equipment", equipmentService.search(q, status));
        model.addAttribute("q", q.strip());
        model.addAttribute("status", status);
        model.addAttribute("statuses", EquipmentStatus.values());
        return "equipements/list";
    }

    @GetMapping("/nouveau")
    public String newForm(Model model) {
        model.addAttribute("equipmentForm", new EquipmentForm());
        prepareForm(model, null);
        return "equipements/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute EquipmentForm equipmentForm,
                        BindingResult errors, Model model, RedirectAttributes redirect) {
        Long id = null;
        if (!errors.hasErrors()) {
            try {
                id = equipmentService.create(equipmentForm);
            } catch (ResponseStatusException exception) {
                addError(errors, exception);
            }
        }
        if (errors.hasErrors()) {
            prepareForm(model, null);
            return "equipements/form";
        }
        redirect.addFlashAttribute("success", "L’équipement a été créé.");
        return "redirect:/equipements/" + id;
    }

    @GetMapping("/{id}")
    public String details(@PathVariable Long id, Model model) {
        prepareDetails(model, id);
        return "equipements/detail";
    }

    @GetMapping("/{id}/modifier")
    public String update(@PathVariable Long id, Model model) {
        model.addAttribute("equipmentForm", equipmentService.prepareModification(id));
        prepareForm(model, id);
        return "equipements/form";
    }

    @PostMapping("/{id}")
    public String saveChanges(@PathVariable Long id,
                                         @Valid @ModelAttribute EquipmentForm equipmentForm,
                                         BindingResult errors, Model model, RedirectAttributes redirect) {
        equipmentService.view(id);
        if (!errors.hasErrors()) {
            try {
                equipmentService.update(id, equipmentForm);
            } catch (ResponseStatusException exception) {
                addError(errors, exception);
            }
        }
        if (errors.hasErrors()) {
            prepareForm(model, id);
            return "equipements/form";
        }
        redirect.addFlashAttribute("success", "L’équipement a été modifié.");
        return "redirect:/equipements/" + id;
    }

    @PostMapping("/{id}/affecter")
    public String assign(@PathVariable Long id, @Valid @ModelAttribute AssignmentForm assignmentForm,
                           BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            prepareDetails(model, id);
            return "equipements/detail";
        }
        try {
            equipmentService.assign(id, assignmentForm);
            redirect.addFlashAttribute("success", "L’affectation a été enregistrée.");
        } catch (ResponseStatusException exception) {
            redirect.addFlashAttribute("error", exception.getReason());
        }
        return "redirect:/equipements/" + id;
    }

    @PostMapping("/{id}/retirer")
    public String remove(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            equipmentService.remove(id);
            redirect.addFlashAttribute("success", "L’équipement a été retiré de la salle.");
        } catch (ResponseStatusException exception) {
            redirect.addFlashAttribute("error", exception.getReason());
        }
        return "redirect:/equipements/" + id;
    }

    @PostMapping("/{id}/maintenance")
    public String maintenance(@PathVariable Long id, RedirectAttributes redirect) {
        equipmentService.setUnderMaintenance(id);
        redirect.addFlashAttribute("success", "L’équipement est maintenant en maintenance.");
        return "redirect:/equipements/" + id;
    }

    @PostMapping("/{id}/remettre-en-service")
    public String restoreToService(@PathVariable Long id, RedirectAttributes redirect) {
        equipmentService.restoreToService(id);
        redirect.addFlashAttribute("success", "L’équipement a été remis en service.");
        return "redirect:/equipements/" + id;
    }

    @GetMapping("/{id}/supprimer")
    public String confirmDeletion(@PathVariable Long id, Model model) {
        model.addAttribute("equipment", equipmentService.view(id));
        model.addAttribute("reservationCount", equipmentService.reservationCount(id));
        return "equipements/delete";
    }

    @PostMapping("/{id}/supprimer")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            equipmentService.delete(id);
            redirect.addFlashAttribute("success", "L’équipement a été supprimé.");
            return "redirect:/equipements";
        } catch (ResponseStatusException exception) {
            redirect.addFlashAttribute("error", exception.getReason());
            return "redirect:/equipements";
        } catch (DataIntegrityViolationException exception) {
            redirect.addFlashAttribute("error",
                    "Un lien encore utilisé empêche la suppression. Aucune donnée n’a été supprimée.");
        } catch (ConcurrencyFailureException exception) {
            redirect.addFlashAttribute("error",
                    "Une autre opération est en cours sur cet équipement ou ses réservations. Réessayez.");
        }
        return "redirect:/equipements/" + id + "/supprimer";
    }

    private void prepareForm(Model model, Long id) {
        model.addAttribute("equipmentId", id);
        model.addAttribute("editing", id != null);
        model.addAttribute("types", equipmentTypeService.list());
        model.addAttribute("rooms", roomService.search("", 0));
        model.addAttribute("mobilities", EquipmentMobility.values());
    }

    private void prepareDetails(Model model, Long id) {
        EquipmentSummary equipment = equipmentService.view(id);
        model.addAttribute("equipment", equipment);
        model.addAttribute("rooms", roomService.search("", 0));
        if (!model.containsAttribute("assignmentForm")) {
            AssignmentForm form = new AssignmentForm();
            form.setRoomId(equipment.roomId());
            model.addAttribute("assignmentForm", form);
        }
    }

    private void addError(BindingResult errors, ResponseStatusException exception) {
        String message = exception.getReason() == null ? "Impossible d’enregistrer l’équipement." : exception.getReason();
        if (exception.getStatusCode() == HttpStatus.CONFLICT && message.contains("référence")) {
            errors.rejectValue("reference", "reference.duplicate", message);
        } else {
            errors.reject("equipement.invalid", message);
        }
    }
}
