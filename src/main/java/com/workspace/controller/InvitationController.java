package com.workspace.controller;

import com.workspace.service.InvitationService;
import com.workspace.service.NotificationAnnulationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class InvitationController {
    private final InvitationService invitations;

    private final NotificationAnnulationService annulations;

    public InvitationController(InvitationService invitations, NotificationAnnulationService annulations) {
        this.invitations = invitations;
        this.annulations = annulations;
    }

    @GetMapping("/notifications")
    public String notifications(Authentication authentication, Model model) {
        model.addAttribute("notifications", invitations.notifications(authentication.getName()));
        model.addAttribute("annulations", annulations.lister(authentication.getName()));
        return "notifications";
    }

    @PostMapping("/notifications/{id:[0-9]+}/lire")
    public String marquerLue(@PathVariable Long id, Authentication authentication) {
        invitations.marquerLue(id, authentication.getName());
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/annulations/{id:[0-9]+}/lire")
    public String marquerAnnulationLue(@PathVariable Long id, Authentication authentication) {
        annulations.marquerLue(id, authentication.getName());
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
