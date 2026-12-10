package com.example.stock.web;

import com.example.stock.model.StockEntrepot;
import com.example.stock.repository.StockEntrepotRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Lecture du stock réparti par entrepôt. */
@RestController
@RequestMapping("/api/stocks")
public class StockController {

    private final StockEntrepotRepository repository;

    public StockController(StockEntrepotRepository repository) {
        this.repository = repository;
    }

    /** Produits dont le stock dans un entrepôt est au seuil d'alerte du produit, ou en dessous. */
    @GetMapping("/alertes")
    public List<StockEntrepot> alertes() {
        return repository.findEnAlerte();
    }

    @GetMapping
    public List<StockEntrepot> lister(@RequestParam(name = "entrepotId", required = false) Long entrepotId) {
        return entrepotId == null
                ? repository.findAllByOrderByEntrepotNomAscProduitNomAsc()
                : repository.findByEntrepotIdOrderByProduitNomAsc(entrepotId);
    }
}
