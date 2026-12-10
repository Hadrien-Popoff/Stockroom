package com.example.stock.web;

import com.example.stock.security.SecuriteService;
import com.example.stock.service.CreationUtilisateurRequest;
import com.example.stock.service.ModificationUtilisateurRequest;
import com.example.stock.service.ReinitialisationMotDePasseRequest;
import com.example.stock.service.UtilisateurDto;
import com.example.stock.service.UtilisateurService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Gestion des comptes : réservée aux responsables (voir SecurityConfig). */
@RestController
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {

    private final UtilisateurService service;
    private final SecuriteService securite;

    public UtilisateurController(UtilisateurService service, SecuriteService securite) {
        this.service = service;
        this.securite = securite;
    }

    @GetMapping
    public List<UtilisateurDto> lister() {
        return service.lister();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UtilisateurDto creer(@Valid @RequestBody CreationUtilisateurRequest request) {
        return service.creer(request);
    }

    /** Change le rôle d'un compte (et son entrepôt s'il devient ou reste magasinier), sans le supprimer. */
    @PutMapping("/{id}/role")
    public UtilisateurDto modifierRole(@PathVariable("id") Long id,
                                       @Valid @RequestBody ModificationUtilisateurRequest request) {
        return service.modifierRole(id, request, securite.courant().getId());
    }

    /** Réinitialisation du mot de passe d'un magasinier (mot de passe oublié). */
    @PutMapping("/{id}/mot-de-passe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reinitialiserMotDePasse(@PathVariable("id") Long id,
                                        @Valid @RequestBody ReinitialisationMotDePasseRequest request) {
        service.reinitialiserMotDePasse(id, request.nouveauMotDePasse());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") Long id) {
        service.supprimer(id, securite.courant());
    }
}
