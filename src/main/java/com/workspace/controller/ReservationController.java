package com.workspace.controller;

import com.workspace.dto.ReservationForm;
import com.workspace.dto.EquipmentReservationForm;
import com.workspace.dto.RoomSummary;
import com.workspace.service.ReservationCalendarService;
import com.workspace.service.ReservationFeedbackService;
import com.workspace.service.ReservationService;
import com.workspace.service.InvitationService;
import com.workspace.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.http.HttpStatus;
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
    private final RoomService roomService;
    private final InvitationService invitationService;
    private final ReservationFeedbackService feedbacks;

    public ReservationController(ReservationService reservationService,
                                 ReservationCalendarService reservationCalendarService,
                                 RoomService roomService,
                                 InvitationService invitationService, ReservationFeedbackService feedbacks) {
        this.reservationService = reservationService;
        this.reservationCalendarService = reservationCalendarService;
        this.roomService = roomService;
        this.invitationService = invitationService;
        this.feedbacks = feedbacks;
    }

    @InitBinder("reservationForm")
    void configureForm(WebDataBinder binder) {
        binder.setAllowedFields("roomIds", "subject", "startDate", "endDate", "participantCount", "equipmentIds", "participantIds");
    }

    @InitBinder("equipmentReservationForm")
    void configureEquipmentForm(WebDataBinder binder) {
        binder.setAllowedFields("subject", "startDay", "startTime", "endDay", "endTime", "equipmentIds");
    }

    @GetMapping
    public String list(Authentication authentication,
                         @RequestParam(defaultValue = "salles") String type, Model model) {
        boolean equipmentOnly = "equipements".equals(type);
        model.addAttribute("reservations", equipmentOnly
                ? reservationService.myEquipmentReservations(authentication.getName())
                : reservationService.myReservations(authentication.getName()));
        model.addAttribute("equipmentOnly", equipmentOnly);
        if (!equipmentOnly) {
            model.addAttribute("invitedReservations", invitationService.notifications(authentication.getName()));
        }
        return "reservations/list";
    }

    @GetMapping("/equipements")
    public String listEquipmentReservations(Authentication authentication, Model model) {
        return "redirect:/reservations?type=equipements";
    }

    @GetMapping("/{id:[0-9]+}")
    public String view(@PathVariable Long id, Authentication authentication, Model model) {
        var reservation = reservationService.view(id, authentication.getName());
        model.addAttribute("reservation", reservation);
        if (reservation.history()) {
            model.addAttribute("feedback", feedbacks.view(id, authentication.getName()));
        }
        return "reservations/detail";
    }

    @GetMapping(value = "/{id:[0-9]+}/agenda.ics", produces = "text/calendar")
    public ResponseEntity<byte[]> addAgenda(@PathVariable Long id, Authentication authentication) {
        byte[] file = reservationCalendarService.generate(id, authentication.getName())
                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/calendar;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"reservation-" + id + ".ics\"")
                .cacheControl(CacheControl.noStore())
                .body(file);
    }

    @GetMapping("/{id:[0-9]+}/modifier")
    public String update(@PathVariable Long id,
                           @RequestParam(name = "salleId", required = false) Set<Long> roomIds,
                           @RequestParam(name = "dateDebut", required = false)
                           @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime startDate,
                           @RequestParam(name = "dateFin", required = false)
                           @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime endDate,
                           Authentication authentication, Model model) {
        ReservationForm form = reservationService.prepareModification(id, authentication.getName());
        if (roomIds != null || startDate != null || endDate != null) {
            if (roomIds == null || roomIds.isEmpty() || startDate == null || endDate == null || !endDate.isAfter(startDate)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sélectionnez un créneau complet.");
            }
            form.setRoomIds(roomIds);
            form.setStartDate(startDate);
            form.setEndDate(endDate);
        }
        model.addAttribute("reservationForm", form);
        model.addAttribute("availableParticipants", reservationService.availableParticipants(authentication.getName()));
        prepareEditForm(model, id, form);
        if (!form.getRoomIds().isEmpty() && Boolean.FALSE.equals(model.getAttribute("selectedTimeSlot"))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Salle introuvable.");
        }
        return "reservations/form";
    }

    @GetMapping("/{id:[0-9]+}/annuler")
    public String confirmCancellation(@PathVariable Long id, Authentication authentication, Model model) {
        var reservation = reservationService.view(id, authentication.getName());
        if (reservation.history()) {
            return "redirect:/reservations/" + id;
        }
        model.addAttribute("reservation", reservation);
        model.addAttribute("historyDeletion", false);
        return "reservations/cancel";
    }

    @PostMapping("/{id:[0-9]+}/annuler")
    public String cancel(@PathVariable Long id, Authentication authentication, RedirectAttributes redirect) {
        boolean equipmentOnly = reservationService.view(id, authentication.getName()).equipmentOnlyReservation();
        reservationService.cancel(id, authentication.getName());
        redirect.addFlashAttribute("success", "La réservation a été annulée.");
        return equipmentOnly ? "redirect:/reservations?type=equipements" : "redirect:/reservations";
    }

    @GetMapping("/{id:[0-9]+}/supprimer-historique")
    public String confirmDeletionHistory(@PathVariable Long id, Authentication authentication, Model model) {
        var reservation = reservationService.view(id, authentication.getName());
        if (!reservation.history()) {
            return "redirect:/reservations/" + id;
        }
        model.addAttribute("reservation", reservation);
        model.addAttribute("historyDeletion", true);
        return "reservations/cancel";
    }

    @PostMapping("/{id:[0-9]+}/supprimer-historique")
    public String deleteHistory(@PathVariable Long id, Authentication authentication,
                                      RedirectAttributes redirect) {
        boolean equipmentOnly = reservationService.view(id, authentication.getName()).equipmentOnlyReservation();
        reservationService.deleteHistory(id, authentication.getName());
        redirect.addFlashAttribute("success", "La réservation a été supprimée de l’historique.");
        return equipmentOnly ? "redirect:/reservations?type=equipements" : "redirect:/reservations";
    }

    @GetMapping("/nouvelle")
    public String newReservation() {
        return "redirect:/reservations/disponibilites";
    }

    @GetMapping("/equipements/nouvelle")
    public String newEquipmentReservation(@RequestParam(name = "equipementId", required = false) Long equipmentId, Model model) {
        EquipmentReservationForm form = new EquipmentReservationForm();
        form.setStartDate(reservationService.now().plusHours(1));
        form.setEndDate(form.getStartDate().plusHours(1));
        if (equipmentId != null && reservationService.bookableEquipment().stream()
                .anyMatch(equipment -> equipment.getId().equals(equipmentId))) {
            form.setEquipmentIds(Set.of(equipmentId));
        }
        model.addAttribute("equipmentReservationForm", form);
        prepareEquipmentForm(model, form);
        return "reservations/equipement-form";
    }

    @PostMapping("/equipements")
    public String reserveEquipment(@Valid @ModelAttribute("equipmentReservationForm") EquipmentReservationForm form,
                                      BindingResult errors, Authentication authentication,
                                      Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                reservationService.createEquipmentReservation(form, authentication.getName());
                redirect.addFlashAttribute("success", "La réservation des équipements a été enregistrée.");
                return "redirect:/reservations?type=equipements";
            } catch (ResponseStatusException exception) {
                errors.reject("reservation.invalid", exception.getReason());
            }
        }
        prepareEquipmentForm(model, form);
        return "reservations/equipement-form";
    }

    @GetMapping("/disponibilites")
    public String availabilities(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "salleId", required = false) Long roomId,
            @RequestParam(required = false) Long reservationId,
            Authentication authentication,
            Model model) {
        ReservationForm update = reservationId == null ? null
                : reservationService.prepareModification(reservationId, authentication.getName());
        LocalDate today = reservationService.today();
        LocalDate displayedDate = date == null ? today : date;
        if (date == null && update != null) {
            displayedDate = update.getStartDate().toLocalDate();
        }
        if (displayedDate.isBefore(today)) {
            displayedDate = today;
            model.addAttribute("error", "Choisissez aujourd’hui ou une date future.");
        }
        model.addAttribute("date", displayedDate);
        model.addAttribute("dateLabel", DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH)
                .format(displayedDate));
        model.addAttribute("minimumDate", today);
        model.addAttribute("previousDate", displayedDate.minusDays(1));
        model.addAttribute("nextDate", displayedDate.plusDays(1));
        var rooms = reservationService.availabilities(displayedDate, reservationId);
        if (roomId != null) {
            Long roomIdSearch = roomId;
            var selectedRoom = rooms.stream()
                    .filter(room -> room.id().equals(roomIdSearch)).findFirst();
            if (selectedRoom.isPresent()) {
                model.addAttribute("selectedRoom", selectedRoom.get().name());
                rooms = rooms.stream().filter(room -> room.id().equals(roomIdSearch)).toList();
            } else {
                model.addAttribute("error", "Cette salle n’est plus disponible.");
                roomId = null;
            }
        }
        model.addAttribute("roomId", roomId);
        model.addAttribute("reservationId", reservationId);
        model.addAttribute("rooms", rooms);
        return "reservations/disponibilites";
    }

    @GetMapping("/nouvelle/formulaire")
    public String form(@RequestParam(name = "salleId", required = false) Set<Long> roomIds,
                             @RequestParam(name = "dateDebut", required = false)
                             @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime startDate,
                             @RequestParam(name = "dateFin", required = false)
                             @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime endDate,
                             Authentication authentication, Model model) {
        ReservationForm form = new ReservationForm();
        form.setRoomIds(roomIds);
        form.setStartDate(startDate);
        form.setEndDate(endDate == null && startDate != null ? startDate.plusHours(1) : endDate);
        model.addAttribute("reservationForm", form);
        model.addAttribute("editing", false);
        prepareForm(model, startDate == null ? reservationService.today() : startDate.toLocalDate(),
                form.getStartDate(), form.getEndDate(), null);
        prepareSelectedRooms(model, form);
        model.addAttribute("availableParticipants", reservationService.availableParticipants(authentication.getName()));
        prepareSelectedTimeSlot(model, form.getRoomId(), startDate, form.getEndDate());
        return "reservations/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute ReservationForm reservationForm, BindingResult errors,
                        Authentication authentication, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                reservationService.create(reservationForm, authentication.getName());
                redirect.addFlashAttribute("success", "La réservation a été enregistrée.");
                return "redirect:/reservations";
            } catch (ResponseStatusException exception) {
                errors.reject("reservation.invalid", exception.getReason());
            }
        }
        LocalDate dateFeedback = reservationForm.getStartDate() == null
                ? reservationService.today() : reservationForm.getStartDate().toLocalDate();
        prepareForm(model, dateFeedback, reservationForm.getStartDate(), reservationForm.getEndDate(), null);
        prepareSelectedRooms(model, reservationForm);
        model.addAttribute("availableParticipants", reservationService.availableParticipants(authentication.getName()));
        prepareSelectedTimeSlot(model, reservationForm.getRoomId(), reservationForm.getStartDate(), reservationForm.getEndDate());
        model.addAttribute("editing", false);
        return "reservations/form";
    }

    @PostMapping("/{id:[0-9]+}/modifier")
    public String saveChanges(@PathVariable Long id,
                                          @Valid @ModelAttribute ReservationForm reservationForm,
                                          BindingResult errors, Authentication authentication,
                                          Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                reservationService.update(id, reservationForm, authentication.getName());
                redirect.addFlashAttribute("success", "La réservation a été modifiée.");
                return "redirect:/reservations";
            } catch (ResponseStatusException exception) {
                errors.reject("reservation.invalid", exception.getReason());
            }
        }
        reservationService.prepareModification(id, authentication.getName());
        model.addAttribute("availableParticipants", reservationService.availableParticipants(authentication.getName()));
        prepareEditForm(model, id, reservationForm);
        return "reservations/form";
    }

    private void prepareEditForm(Model model, Long id, ReservationForm form) {
        LocalDate dateFeedback = form.getStartDate() == null
                ? reservationService.today() : form.getStartDate().toLocalDate();
        prepareForm(model, dateFeedback, form.getStartDate(), form.getEndDate(), id);
        prepareSelectedRooms(model, form);
        model.addAttribute("editing", true);
        model.addAttribute("reservationId", id);
        prepareSelectedTimeSlot(model, form.getRoomId(), form.getStartDate(), form.getEndDate());
    }

    private void prepareForm(Model model, LocalDate dateFeedback, LocalDateTime startDate,
                             LocalDateTime endDate, Long ignoredReservationId) {
        model.addAttribute("rooms", roomService.search("", 0));
        model.addAttribute("equipment", reservationService.bookableEquipment());
        model.addAttribute("hasEquipmentPeriod", startDate != null && endDate != null && endDate.isAfter(startDate));
        model.addAttribute("unavailableEquipmentIds",
                reservationService.unavailableEquipmentIds(startDate, endDate, ignoredReservationId));
        model.addAttribute("minimumDate", reservationService.today());
        model.addAttribute("minimumDateTime", reservationService.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")));
        model.addAttribute("returnDate", dateFeedback);
    }

    private void prepareSelectedRooms(Model model, ReservationForm form) {
        Set<Long> selectedIds = form.getRoomIds();
        model.addAttribute("selectedRooms", roomService.search("", 0).stream()
                .filter(room -> selectedIds.contains(room.id()))
                .toList());
    }

    private void prepareEquipmentForm(Model model, EquipmentReservationForm form) {
        LocalDateTime minimum = reservationService.now();
        model.addAttribute("equipment", reservationService.bookableEquipment());
        model.addAttribute("minimumDate", minimum.toLocalDate());
        model.addAttribute("minimumTime", minimum.toLocalTime()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")));
    }

    private void prepareSelectedTimeSlot(Model model, Long roomId, LocalDateTime startDate, LocalDateTime endDate) {
        RoomSummary room = roomId == null ? null : roomService.search("", 0).stream()
                .filter(candidate -> candidate.id().equals(roomId))
                .findFirst().orElse(null);
        boolean selected = room != null && startDate != null && endDate != null && endDate.isAfter(startDate);
        model.addAttribute("selectedTimeSlot", selected);
        if (selected) {
            DateTimeFormatter format = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy 'à' HH:mm", Locale.FRENCH);
            model.addAttribute("selectedRoom", room);
            model.addAttribute("selectedStartDate", format.format(startDate));
            model.addAttribute("selectedEndDate", format.format(endDate));
        }
    }
}
