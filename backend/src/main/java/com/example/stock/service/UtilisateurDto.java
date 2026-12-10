package com.example.stock.service;

import com.example.stock.model.Entrepot;
import com.example.stock.model.Role;
import com.example.stock.model.Utilisateur;

/** Vue d'un compte exposée par l'API : jamais le mot de passe, ni son empreinte. */
public record UtilisateurDto(Long id, String pseudo, Role role, Long entrepotId, String entrepotNom) {

    public static UtilisateurDto de(Utilisateur u) {
        Entrepot e = u.getEntrepot();
        return new UtilisateurDto(u.getId(), u.getPseudo(), u.getRole(),
                e == null ? null : e.getId(), e == null ? null : e.getNom());
    }
}
