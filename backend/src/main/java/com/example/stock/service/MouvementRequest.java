package com.example.stock.service;

import com.example.stock.model.TypeMouvement;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MouvementRequest(
        @NotNull(message = "Le produit est obligatoire") Long produitId,
        @NotNull(message = "L'entrepôt est obligatoire") Long entrepotId,
        @NotNull(message = "Le type de mouvement est obligatoire") TypeMouvement type,
        @Min(value = 1, message = "La quantité doit être d'au moins 1") int quantite,
        String commentaire) {
}
