package com.workspace.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class InscriptionForm {
    @NotBlank
    @Size(max = 100)
    private String nom;

    @NotBlank
    @Size(max = 100)
    private String prenom;

    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    @Size(max = 30, message = "Le téléphone ne peut pas dépasser 30 caractères.")
    @Pattern(regexp = "(?:\\+?[0-9]+(?:[ .\\-][0-9]+)*)?",
            message = "Renseignez un numéro de téléphone valide.")
    private String telephone;

    @NotBlank
    @Size(min = 8, max = 72)
    private String motDePasse;

    @NotBlank
    private String confirmation;

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
    public String getConfirmation() { return confirmation; }
    public void setConfirmation(String confirmation) { this.confirmation = confirmation; }
}
