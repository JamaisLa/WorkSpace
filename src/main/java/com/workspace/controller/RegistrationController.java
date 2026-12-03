package com.workspace.controller;

import com.workspace.form.RegistrationForm;
import com.workspace.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class RegistrationController {
    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/inscription")
    public String showForm(Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        return "inscription";
    }

    @PostMapping("/inscription")
    public String register(@Valid @ModelAttribute("registrationForm") RegistrationForm form,
                           BindingResult bindingResult) {
        if (!bindingResult.hasFieldErrors("password")
                && !form.getPassword().equals(form.getConfirmation())) {
            bindingResult.rejectValue("confirmation", "confirmation.differente",
                    "Les mots de passe ne correspondent pas.");
        }

        if (bindingResult.hasErrors()) {
            return "inscription";
        }

        if (!registrationService.register(form)) {
            bindingResult.rejectValue("email", "email.dejaUtilise",
                    "Un compte existe déjà avec cette adresse email.");
            return "inscription";
        }

        return "redirect:/connexion?inscription";
    }
}
