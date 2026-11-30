package com.workspace.controller;

import com.workspace.service.InvitationService;
import com.workspace.service.NotificationAnnulationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(annotations = Controller.class)
public class NavigationModelAdvice {
    private final InvitationService invitations;

    private final NotificationAnnulationService annulations;

    public NavigationModelAdvice(InvitationService invitations, NotificationAnnulationService annulations) {
        this.invitations = invitations;
        this.annulations = annulations;
    }

    @ModelAttribute("notificationsNonLues")
    public boolean notificationsNonLues(Authentication authentication) {
        return authentication != null && (invitations.existeNonLue(authentication.getName())
                || annulations.existeNonLue(authentication.getName()));
    }


    @ModelAttribute("admin")
    public boolean admin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
