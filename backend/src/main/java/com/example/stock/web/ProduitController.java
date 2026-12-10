package com.example.stock.web;

import com.example.stock.model.Produit;
import com.example.stock.service.ProduitService;
import com.example.stock.service.StatsStock;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ProduitController {

    private final ProduitService service;

    public ProduitController(ProduitService service) {
        this.service = service;
    }

    @GetMapping("/produits")
    public List<Produit> lister() {
        return service.lister();
    }

    @GetMapping("/produits/{id}")
    public Produit trouver(@PathVariable("id") Long id) {
        return service.trouver(id);
    }

    /** entrepotId : entrepôt qui reçoit la quantité initiale (obligatoire si la quantité est > 0). */
    @PostMapping("/produits")
    @ResponseStatus(HttpStatus.CREATED)
    public Produit creer(@Valid @RequestBody Produit produit,
                         @RequestParam(name = "entrepotId", required = false) Long entrepotId) {
        return service.creer(produit, entrepotId);
    }

    @PutMapping("/produits/{id}")
    public Produit modifier(@PathVariable("id") Long id, @Valid @RequestBody Produit produit) {
        return service.modifier(id, produit);
    }

    @DeleteMapping("/produits/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") Long id) {
        service.supprimer(id);
    }

    @GetMapping("/stats")
    public StatsStock stats() {
        return service.stats();
    }
}
