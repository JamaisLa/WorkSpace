package com.workspace.security;

import com.workspace.model.Employee;
import com.workspace.repository.EmployeeRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class EmployeeUserDetailsService implements UserDetailsService {
    private final EmployeeRepository employeeRepository;

    public EmployeeUserDetailsService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        Employee employee = employeeRepository.findByLoginIdentifierIgnoreCase(identifier)
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable"));

        return User.withUsername(employee.getLoginIdentifier())
                .password(employee.getPasswordHash())
                .roles(employee.getRole().name())
                .build();
    }
}
