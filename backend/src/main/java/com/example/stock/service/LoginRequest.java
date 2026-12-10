package com.example.stock.service;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Le pseudo est obligatoire") String pseudo,
        @NotBlank(message = "Le mot de passe est obligatoire") String motDePasse) {
}
