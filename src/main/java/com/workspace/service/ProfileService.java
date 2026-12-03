package com.workspace.service;

import com.workspace.dto.ProfileForm;
import com.workspace.model.Employee;
import com.workspace.repository.EmployeeRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.workspace.dto.PasswordForm;

import java.util.Locale;

@Service
@Validated
@Transactional(readOnly = true)
public class ProfileService {
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileService(EmployeeRepository employeeRepository, PasswordEncoder passwordEncoder) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public ProfileForm prepare(@NotBlank String loginIdentifier) {
        Employee employee = find(loginIdentifier);
        ProfileForm form = new ProfileForm();
        form.setName(employee.getName());
        form.setFirstName(employee.getFirstName());
        form.setEmail(employee.getEmail());
        form.setPhone(employee.getPhone());
        return form;
    }

    @Transactional
    public String update(@NotBlank String loginIdentifier, @Valid ProfileForm form) {
        Employee employee = find(loginIdentifier);
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, employee.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cette adresse e-mail est déjà utilisée par un autre compte.");
        }

        employee.setName(form.getName());
        employee.setFirstName(form.getFirstName());
        employee.setEmail(email);
        employee.setLoginIdentifier(email);
        employee.setPhone(form.getPhone());
        return email;
    }

    @Transactional
    public void updatePassword(@NotBlank String loginIdentifier, @Valid PasswordForm form) {
        Employee employee = find(loginIdentifier);
        if (!passwordEncoder.matches(form.getCurrentPassword(), employee.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le mot de passe actuel est incorrect.");
        }
        employee.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
    }

    private Employee find(String loginIdentifier) {
        return employeeRepository.findByLoginIdentifierIgnoreCase(loginIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte employé introuvable."));
    }
}
