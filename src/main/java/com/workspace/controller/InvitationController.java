package com.workspace.controller;

import com.workspace.service.InvitationService;
import com.workspace.service.ReservationNotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class InvitationController {
    private final InvitationService invitations;

    private final ReservationNotificationService reservationTracking;

    public InvitationController(InvitationService invitations, ReservationNotificationService reservationTracking) {
        this.invitations = invitations;
        this.reservationTracking = reservationTracking;
    }

    @GetMapping("/notifications")
    public String notifications(Authentication authentication, Model model) {
        model.addAttribute("notifications", invitations.notifications(authentication.getName()));
        model.addAttribute("reservationTracking", reservationTracking.list(authentication.getName()));
        return "notifications";
    }

    @PostMapping("/notifications/tout-lire")
    public String markAllAsRead(Authentication authentication) {
        invitations.markAllAsRead(authentication.getName());
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/{id:[0-9]+}/lire")
    public String markAsRead(@PathVariable Long id, Authentication authentication) {
        invitations.markAsRead(id, authentication.getName());
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/annulations/{id:[0-9]+}/lire")
    public String markTrackingLu(@PathVariable Long id, Authentication authentication) {
        reservationTracking.markAsRead(id, authentication.getName());
        return "redirect:/notifications";
    }

    @GetMapping("/reservations/invitations/{id:[0-9]+}")
    public String viewInvitation(@PathVariable Long id, Authentication authentication, Model model) {
        var invitation = invitations.view(id, authentication.getName());
        model.addAttribute("reservation", invitation.reservation());
        model.addAttribute("invitationOrganizer", invitation.organizer());
        return "reservations/detail";
    }
}
