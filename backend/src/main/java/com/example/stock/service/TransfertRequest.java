package com.example.stock.service;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record TransfertRequest(
        @NotNull(message = "Le produit est obligatoire") Long produitId,
        @NotNull(message = "L'entrepôt source est obligatoire") Long entrepotSourceId,
        @NotNull(message = "L'entrepôt de destination est obligatoire") Long entrepotDestinationId,
        @Min(value = 1, message = "La quantité doit être d'au moins 1") int quantite,
        String commentaire) {
}
