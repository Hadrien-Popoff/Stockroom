package com.example.stock.web;

import com.example.stock.model.Utilisateur;
import com.example.stock.security.JwtService;
import com.example.stock.security.SecuriteService;
import com.example.stock.service.ChangementMotDePasseRequest;
import com.example.stock.service.LoginRequest;
import com.example.stock.service.LoginResponse;
import com.example.stock.service.UtilisateurDto;
import com.example.stock.service.UtilisateurService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UtilisateurService utilisateurs;
    private final JwtService jwt;
    private final SecuriteService securite;

    public AuthController(UtilisateurService utilisateurs, JwtService jwt, SecuriteService securite) {
        this.utilisateurs = utilisateurs;
        this.jwt = jwt;
        this.securite = securite;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        Utilisateur u = utilisateurs.authentifier(request.pseudo(), request.motDePasse());
        return new LoginResponse(jwt.generer(u), UtilisateurDto.de(u));
    }

    /** Renvoie un nouveau jeton : le changement de mot de passe ferme les anciens, y compris celui de l'appelant. */
    @PutMapping("/mot-de-passe")
    public LoginResponse changerMotDePasse(@Valid @RequestBody ChangementMotDePasseRequest request) {
        Utilisateur u = utilisateurs.changerMotDePasse(
                securite.courant().getId(), request.motDePasseActuel(), request.nouveauMotDePasse());
        return new LoginResponse(jwt.generer(u), UtilisateurDto.de(u));
    }

    @GetMapping("/me")
    public UtilisateurDto moi() {
        return UtilisateurDto.de(securite.courant());
    }
}
