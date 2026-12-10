package com.example.stock.web;

import com.example.stock.model.MouvementStock;
import com.example.stock.security.SecuriteService;
import com.example.stock.service.MouvementRequest;
import com.example.stock.service.MouvementService;
import com.example.stock.service.TransfertRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/mouvements")
public class MouvementController {

    private final MouvementService service;
    private final SecuriteService securite;

    public MouvementController(MouvementService service, SecuriteService securite) {
        this.service = service;
        this.securite = securite;
    }

    @GetMapping
    public List<MouvementStock> derniers() {
        return service.derniers();
    }

    /** Entrée ou sortie : un magasinier est limité à son entrepôt, un responsable peut choisir n'importe lequel. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MouvementStock enregistrer(@Valid @RequestBody MouvementRequest request) {
        securite.verifierPeutGererEntrepot(request.entrepotId());
        return service.enregistrer(request);
    }

    /** Réservé aux responsables (voir SecurityConfig). */
    @PostMapping("/transfert")
    @ResponseStatus(HttpStatus.CREATED)
    public List<MouvementStock> transferer(@Valid @RequestBody TransfertRequest request) {
        return service.transferer(request);
    }
}
