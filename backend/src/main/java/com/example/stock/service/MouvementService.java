package com.example.stock.service;

import com.example.stock.exception.RequeteInvalideException;
import com.example.stock.exception.ResourceNotFoundException;
import com.example.stock.exception.StockInsuffisantException;
import com.example.stock.model.*;
import com.example.stock.repository.EntrepotRepository;
import com.example.stock.repository.MouvementStockRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.StockEntrepotRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Seul point d'entrée pour modifier les quantités. Le stock d'un produit est tenu à deux niveaux :
 * par entrepôt (StockEntrepot) et en total (Produit.quantite, somme de tous les entrepôts).
 */
@Service
@Transactional(readOnly = true)
public class MouvementService {

    private final MouvementStockRepository mouvements;
    private final ProduitRepository produits;
    private final EntrepotRepository entrepots;
    private final StockEntrepotRepository stocks;

    public MouvementService(MouvementStockRepository mouvements,
                            ProduitRepository produits,
                            EntrepotRepository entrepots,
                            StockEntrepotRepository stocks) {
        this.mouvements = mouvements;
        this.produits = produits;
        this.entrepots = entrepots;
        this.stocks = stocks;
    }

    public List<MouvementStock> derniers() {
        return mouvements.findTop100ByOrderByDateDesc();
    }

    @Transactional
    public MouvementStock enregistrer(MouvementRequest req) {
        Produit produit = produit(req.produitId());
        Entrepot entrepot = entrepot(req.entrepotId());
        return appliquer(produit, entrepot, req.type(), req.quantite(), req.commentaire());
    }

    /** Un transfert = une sortie dans l'entrepôt source + une entrée dans l'entrepôt de destination. */
    @Transactional
    public List<MouvementStock> transferer(TransfertRequest req) {
        if (req.entrepotSourceId().equals(req.entrepotDestinationId())) {
            throw new RequeteInvalideException("L'entrepôt de destination doit être différent de l'entrepôt source.");
        }
        Produit produit = produit(req.produitId());
        Entrepot source = entrepot(req.entrepotSourceId());
        Entrepot destination = entrepot(req.entrepotDestinationId());

        String suite = (req.commentaire() == null || req.commentaire().isBlank()) ? "" : " — " + req.commentaire();
        MouvementStock sortie = appliquer(produit, source, TypeMouvement.SORTIE, req.quantite(),
                "Transfert vers " + destination.getNom() + suite);
        MouvementStock entree = appliquer(produit, destination, TypeMouvement.ENTREE, req.quantite(),
                "Transfert depuis " + source.getNom() + suite);
        return List.of(sortie, entree);
    }

    private MouvementStock appliquer(Produit produit, Entrepot entrepot, TypeMouvement type,
                                     int quantite, String commentaire) {
        StockEntrepot ligne = stocks.findByProduitIdAndEntrepotId(produit.getId(), entrepot.getId())
                .orElseGet(() -> {
                    StockEntrepot s = new StockEntrepot();
                    s.setProduit(produit);
                    s.setEntrepot(entrepot);
                    s.setQuantite(0);
                    return s;
                });

        if (type == TypeMouvement.SORTIE && quantite > ligne.getQuantite()) {
            throw new StockInsuffisantException(
                    "Stock insuffisant pour « " + produit.getNom() + " » dans « " + entrepot.getNom() + " » : "
                            + ligne.getQuantite() + " en stock, " + quantite + " demandé(s).");
        }

        int delta = (type == TypeMouvement.SORTIE) ? -quantite : quantite;
        ligne.setQuantite(ligne.getQuantite() + delta);
        stocks.save(ligne);

        produit.setQuantite(produit.getQuantite() + delta);
        produits.save(produit);

        MouvementStock m = new MouvementStock();
        m.setProduit(produit);
        m.setEntrepot(entrepot);
        m.setType(type);
        m.setQuantite(quantite);
        m.setCommentaire(commentaire);
        m.setDate(LocalDateTime.now());
        return mouvements.save(m);
    }

    private Produit produit(Long id) {
        return produits.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produit introuvable (id " + id + ")"));
    }

    private Entrepot entrepot(Long id) {
        return entrepots.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entrepôt introuvable (id " + id + ")"));
    }
}
