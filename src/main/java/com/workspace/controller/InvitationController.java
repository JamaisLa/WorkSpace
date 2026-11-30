package com.workspace.controller;

import com.workspace.service.InvitationService;
import com.workspace.service.NotificationReservationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class InvitationController {
    private final InvitationService invitations;

    private final NotificationReservationService suiviReservations;

    public InvitationController(InvitationService invitations, NotificationReservationService suiviReservations) {
        this.invitations = invitations;
        this.suiviReservations = suiviReservations;
    }

    @GetMapping("/notifications")
    public String notifications(Authentication authentication, Model model) {
        model.addAttribute("notifications", invitations.notifications(authentication.getName()));
        model.addAttribute("suiviReservations", suiviReservations.lister(authentication.getName()));
        return "notifications";
    }

    @PostMapping("/notifications/tout-lire")
    public String marquerToutesLues(Authentication authentication) {
        invitations.marquerToutesLues(authentication.getName());
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/{id:[0-9]+}/lire")
    public String marquerLue(@PathVariable Long id, Authentication authentication) {
        invitations.marquerLue(id, authentication.getName());
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/annulations/{id:[0-9]+}/lire")
    public String marquerSuiviLu(@PathVariable Long id, Authentication authentication) {
        suiviReservations.marquerLue(id, authentication.getName());
        return "redirect:/notifications";
    }

    @GetMapping("/reservations/invitations/{id:[0-9]+}")
    public String consulterInvitation(@PathVariable Long id, Authentication authentication, Model model) {
        var invitation = invitations.consulter(id, authentication.getName());
        model.addAttribute("reservation", invitation.reservation());
        model.addAttribute("organisateurInvitation", invitation.organisateur());
        return "reservations/detail";
    }
}
