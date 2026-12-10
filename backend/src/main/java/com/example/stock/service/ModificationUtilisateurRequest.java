package com.example.stock.service;

import com.example.stock.model.Role;
import jakarta.validation.constraints.NotNull;

/** Nouveau rôle d'un compte ; l'entrepôt est obligatoire pour un magasinier et ignoré pour un responsable. */
public record ModificationUtilisateurRequest(
        @NotNull(message = "Le rôle est obligatoire") Role role,
        Long entrepotId) {
}
