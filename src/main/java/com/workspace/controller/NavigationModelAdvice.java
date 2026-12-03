package com.workspace.controller;

import com.workspace.service.InvitationService;
import com.workspace.service.ReservationNotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(annotations = Controller.class)
public class NavigationModelAdvice {
    private final InvitationService invitations;

    private final ReservationNotificationService reservationTracking;

    public NavigationModelAdvice(InvitationService invitations, ReservationNotificationService reservationTracking) {
        this.invitations = invitations;
        this.reservationTracking = reservationTracking;
    }

    @ModelAttribute("hasUnreadNotifications")
    public boolean notificationsUnread(Authentication authentication) {
        return authentication != null && (invitations.hasUnread(authentication.getName())
                || reservationTracking.hasUnread(authentication.getName()));
    }


    @ModelAttribute("admin")
    public boolean admin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
