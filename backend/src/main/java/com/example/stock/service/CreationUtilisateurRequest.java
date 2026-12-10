package com.example.stock.service;

import com.example.stock.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreationUtilisateurRequest(
        @NotBlank(message = "Le pseudo est obligatoire") String pseudo,
        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 6, message = "Le mot de passe doit faire au moins 6 caractères") String motDePasse,
        @NotNull(message = "Le rôle est obligatoire") Role role,
        Long entrepotId) {
}
