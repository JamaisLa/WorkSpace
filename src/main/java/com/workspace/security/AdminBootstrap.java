package com.workspace.security;

import com.workspace.model.Employee;
import com.workspace.model.EmployeeRole;
import com.workspace.repository.EmployeeRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrap(EmployeeRepository employeeRepository, PasswordEncoder passwordEncoder) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!employeeRepository.existsByRole(EmployeeRole.ADMIN)) {
            employeeRepository.save(new Employee(
                    "Administrateur",
                    "WorkSpace",
                    "admin@workspace.invalid",
                    "admin",
                    null,
                    passwordEncoder.encode("admin"),
                    EmployeeRole.ADMIN
            ));
        }
    }
}
