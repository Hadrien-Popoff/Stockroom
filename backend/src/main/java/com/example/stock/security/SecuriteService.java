package com.example.stock.security;

import com.example.stock.exception.AccesInterditException;
import com.example.stock.model.Role;
import com.example.stock.model.Utilisateur;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Accès à l'utilisateur connecté et règles d'autorisation qui dépendent des données (entrepôt d'affectation). */
@Component
public class SecuriteService {

    public Utilisateur courant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Utilisateur utilisateur)) {
            throw new AccesInterditException("Authentification requise.");
        }
        return utilisateur;
    }

    /** Un responsable gère tous les entrepôts ; un magasinier uniquement celui auquel il est affecté. */
    public void verifierPeutGererEntrepot(Long entrepotId) {
        Utilisateur u = courant();
        if (u.getRole() == Role.RESPONSABLE) return;
        if (u.getEntrepot() == null || !u.getEntrepot().getId().equals(entrepotId)) {
            throw new AccesInterditException("Vous ne pouvez gérer que le stock de votre entrepôt.");
        }
    }
}
