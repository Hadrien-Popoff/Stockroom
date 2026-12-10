package com.example.stock.service;

import com.example.stock.exception.ConflitException;
import com.example.stock.exception.RequeteInvalideException;
import com.example.stock.exception.ResourceNotFoundException;
import com.example.stock.model.Produit;
import com.example.stock.model.TypeMouvement;
import com.example.stock.repository.EntrepotRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.StockEntrepotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProduitService {

    private final ProduitRepository repository;
    private final EntrepotRepository entrepots;
    private final StockEntrepotRepository stocks;
    private final MouvementService mouvementService;

    public ProduitService(ProduitRepository repository,
                          EntrepotRepository entrepots,
                          StockEntrepotRepository stocks,
                          MouvementService mouvementService) {
        this.repository = repository;
        this.entrepots = entrepots;
        this.stocks = stocks;
        this.mouvementService = mouvementService;
    }

    public List<Produit> lister() {
        return repository.findAll();
    }

    public Produit trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable (id " + id + ")"));
    }

    public StatsStock stats() {
        return new StatsStock(
                repository.count(),
                repository.valeurTotaleStock(),
                stocks.findEnAlerte().size(),
                repository.countByQuantite(0),
                entrepots.count());
    }

    /**
     * Crée un produit. Si une quantité initiale est fournie, elle est reçue dans l'entrepôt indiqué
     * sous la forme d'un mouvement d'entrée « Stock initial ».
     */
    @Transactional
    public Produit creer(Produit produit, Long entrepotId) {
        if (repository.existsByReference(produit.getReference())) {
            throw new ConflitException("La référence « " + produit.getReference() + " » est déjà utilisée.");
        }
        int initial = produit.getQuantite();
        if (initial > 0 && entrepotId == null) {
            throw new RequeteInvalideException("Choisissez l'entrepôt qui reçoit le stock initial.");
        }

        produit.setId(null);
        produit.setQuantite(0);
        Produit cree = repository.save(produit);

        if (initial > 0) {
            mouvementService.enregistrer(
                    new MouvementRequest(cree.getId(), entrepotId, TypeMouvement.ENTREE, initial, "Stock initial"));
        }
        return cree;
    }

    /** La quantité n'est pas modifiable ici : elle évolue uniquement via les mouvements de stock. */
    @Transactional
    public Produit modifier(Long id, Produit donnees) {
        Produit existant = trouver(id);
        if (repository.existsByReferenceAndIdNot(donnees.getReference(), id)) {
            throw new ConflitException("La référence « " + donnees.getReference() + " » est déjà utilisée.");
        }
        existant.setReference(donnees.getReference());
        existant.setNom(donnees.getNom());
        existant.setDescription(donnees.getDescription());
        existant.setCategorie(donnees.getCategorie());
        existant.setPrix(donnees.getPrix());
        existant.setSeuilAlerte(donnees.getSeuilAlerte());
        return repository.save(existant);
    }

    @Transactional
    public void supprimer(Long id) {
        Produit produit = trouver(id);
        stocks.deleteByProduitId(id);
        repository.delete(produit);
        repository.flush(); // déclenche l'erreur d'intégrité (et annule tout) si des mouvements existent
    }
}
