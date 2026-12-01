package com.workspace.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    @Order(1)
    SecurityFilterChain salleApiSecurity(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/api/v1/salles", "/api/v1/salles/**")
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/**").authenticated()
                        .requestMatchers(HttpMethod.HEAD, "/**").authenticated()
                        .anyRequest().hasRole("ADMIN"))
                .httpBasic(Customizer.withDefaults())
                .build();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/", "/inscription", "/connexion", "/css/**").permitAll()
                        .requestMatchers("/admin/logs", "/admin/logs/**").hasRole("ADMIN")
                        .requestMatchers("/reservations", "/reservations/**").hasRole("EMPLOYE")
                        .requestMatchers(HttpMethod.GET, "/salles/nouveau", "/salles/*/modifier",
                                "/salles/*/supprimer").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/salles", "/salles/{id:[0-9]+}").authenticated()
                        .requestMatchers("/salles", "/salles/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/equipements/nouveau", "/equipements/*/modifier",
                                "/equipements/*/supprimer").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/equipements", "/equipements/*").authenticated()
                        .requestMatchers("/equipements", "/equipements/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/connexion")
                        .loginProcessingUrl("/connexion")
                        .usernameParameter("identifiant")
                        .passwordParameter("motDePasse")
                        .defaultSuccessUrl("/", true)
                        .permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/"))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
