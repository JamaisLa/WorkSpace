package com.workspace.service;

import com.workspace.form.RegistrationForm;
import com.workspace.model.Employee;
import com.workspace.model.EmployeeRole;
import com.workspace.repository.EmployeeRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class RegistrationService {
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(EmployeeRepository employeeRepository, PasswordEncoder passwordEncoder) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public boolean register(RegistrationForm form) {
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            return false;
        }

        Employee employee = new Employee(
                form.getName().trim(),
                form.getFirstName().trim(),
                email,
                email,
                form.getPhone() == null || form.getPhone().isBlank()
                        ? null : form.getPhone().trim(),
                passwordEncoder.encode(form.getPassword()),
                EmployeeRole.EMPLOYEE
        );
        employeeRepository.save(employee);
        return true;
    }
}
