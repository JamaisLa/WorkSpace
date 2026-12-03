package com.workspace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ProfileForm {
    @NotBlank(message = "Renseignez votre nom.")
    @Size(max = 100, message = "Le nom ne peut pas dépasser 100 caractères.")
    private String name;

    @NotBlank(message = "Renseignez votre prénom.")
    @Size(max = 100, message = "Le prénom ne peut pas dépasser 100 caractères.")
    private String firstName;

    @NotBlank(message = "Renseignez votre adresse e-mail.")
    @Email(message = "Renseignez une adresse e-mail valide.")
    @Size(max = 254, message = "L’adresse e-mail est trop longue.")
    private String email;

    @Size(max = 30, message = "Le téléphone ne peut pas dépasser 30 caractères.")
    private String phone;

    public String getName() { return name; }
    public void setName(String name) { this.name = name == null ? null : name.strip(); }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName == null ? null : firstName.strip(); }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null ? null : email.strip().toLowerCase(java.util.Locale.ROOT); }
    public String getPhone() { return phone; }
    public void setPhone(String phone) {
        this.phone = phone == null || phone.isBlank() ? null : phone.strip();
    }
}
