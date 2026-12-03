package com.workspace.controller;

import com.workspace.dto.ProfileForm;
import com.workspace.dto.PasswordForm;
import com.workspace.security.EmployeeUserDetailsService;
import com.workspace.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profil")
public class ProfileController {
    private final ProfileService profileService;
    private final EmployeeUserDetailsService userDetailsService;
    private final HttpSessionSecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

    public ProfileController(ProfileService profileService, EmployeeUserDetailsService userDetailsService) {
        this.profileService = profileService;
        this.userDetailsService = userDetailsService;
    }

    @InitBinder("profileForm")
    void configureForm(WebDataBinder binder) {
        binder.setAllowedFields("name", "firstName", "email", "phone");
    }

    @InitBinder("passwordForm")
    void configurePasswordForm(WebDataBinder binder) {
        binder.setAllowedFields("currentPassword", "newPassword", "confirmation");
    }

    @GetMapping
    public String show(Authentication authentication, Model model) {
        model.addAttribute("profileForm", profileService.prepare(authentication.getName()));
        model.addAttribute("passwordForm", new PasswordForm());
        return "profil";
    }

    @PostMapping
    public String update(@Valid @ModelAttribute ProfileForm profileForm, BindingResult errors,
                           Authentication authentication, HttpServletRequest request,
                           HttpServletResponse response, Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                String nouvelIdentifier = profileService.update(authentication.getName(), profileForm);
                UserDetails utilisateur = userDetailsService.loadUserByUsername(nouvelIdentifier);
                UsernamePasswordAuthenticationToken newAuthentification = new UsernamePasswordAuthenticationToken(
                        utilisateur, null, utilisateur.getAuthorities());
                newAuthentification.setDetails(authentication.getDetails());
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(newAuthentification);
                SecurityContextHolder.setContext(context);
                securityContextRepository.saveContext(context, request, response);
                redirect.addFlashAttribute("success", "Votre profil a été mis à jour.");
                return "redirect:/profil";
            } catch (ResponseStatusException exception) {
                if (exception.getStatusCode() == HttpStatus.CONFLICT) {
                    errors.rejectValue("email", "email.duplicate", exception.getReason());
                } else {
                    errors.reject("profil.invalid", exception.getReason());
                }
            }
        }
        model.addAttribute("profileForm", profileForm);
        model.addAttribute("passwordForm", new PasswordForm());
        return "profil";
    }

    @PostMapping("/mot-de-passe")
    public String updatePassword(@Valid @ModelAttribute PasswordForm passwordForm,
                                    BindingResult errors, Authentication authentication,
                                    Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors() && !passwordForm.getNewPassword().equals(passwordForm.getConfirmation())) {
            errors.rejectValue("confirmation", "confirmation.mismatch",
                    "La confirmation ne correspond pas au nouveau mot de passe.");
        }
        if (!errors.hasErrors()) {
            try {
                profileService.updatePassword(authentication.getName(), passwordForm);
                redirect.addFlashAttribute("passwordSuccess", "Votre mot de passe a été modifié.");
                return "redirect:/profil";
            } catch (ResponseStatusException exception) {
                if (exception.getStatusCode() == HttpStatus.CONFLICT) {
            errors.rejectValue("currentPassword", "password.incorrect", exception.getReason());
                } else {
                    errors.reject("password.invalid", exception.getReason());
                }
            }
        }
        model.addAttribute("profileForm", profileService.prepare(authentication.getName()));
        model.addAttribute("passwordForm", passwordForm);
        return "profil";
    }
}
