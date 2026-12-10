package com.example.stock;

import com.example.stock.exception.RequeteInvalideException;
import com.example.stock.exception.StockInsuffisantException;
import com.example.stock.model.Entrepot;
import com.example.stock.model.Produit;
import com.example.stock.model.TypeMouvement;
import com.example.stock.repository.EntrepotRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.StockEntrepotRepository;
import com.example.stock.service.MouvementRequest;
import com.example.stock.service.MouvementService;
import com.example.stock.service.TransfertRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class MouvementServiceTest {

    @Autowired MouvementService service;
    @Autowired ProduitRepository produits;
    @Autowired EntrepotRepository entrepots;
    @Autowired StockEntrepotRepository stocks;

    private Produit nouveauProduit() {
        Produit p = new Produit();
        p.setReference("TEST-" + System.nanoTime());
        p.setNom("Produit de test");
        p.setPrix(BigDecimal.TEN);
        p.setQuantite(0);
        p.setSeuilAlerte(2);
        return produits.save(p);
    }

    private Entrepot nouvelEntrepot() {
        Entrepot e = new Entrepot();
        e.setCode("T-" + System.nanoTime());
        e.setNom("Entrepôt de test");
        return entrepots.save(e);
    }

    private MouvementRequest mouvement(Produit p, Entrepot e, TypeMouvement type, int quantite) {
        return new MouvementRequest(p.getId(), e.getId(), type, quantite, null);
    }

    private int stockDans(Produit p, Entrepot e) {
        return stocks.findByProduitIdAndEntrepotId(p.getId(), e.getId()).orElseThrow().getQuantite();
    }

    @Test
    void entreeAugmenteLeStockDeLEntrepotEtLeTotal() {
        Produit p = nouveauProduit();
        Entrepot e = nouvelEntrepot();
        service.enregistrer(mouvement(p, e, TypeMouvement.ENTREE, 10));
        assertEquals(10, stockDans(p, e));
        assertEquals(10, p.getQuantite());
    }

    @Test
    void sortieDiminueLeStock() {
        Produit p = nouveauProduit();
        Entrepot e = nouvelEntrepot();
        service.enregistrer(mouvement(p, e, TypeMouvement.ENTREE, 5));
        service.enregistrer(mouvement(p, e, TypeMouvement.SORTIE, 3));
        assertEquals(2, stockDans(p, e));
        assertEquals(2, p.getQuantite());
    }

    @Test
    void sortieSuperieureAuStockDeLEntrepotEstRefusee() {
        Produit p = nouveauProduit();
        Entrepot a = nouvelEntrepot();
        Entrepot b = nouvelEntrepot();
        service.enregistrer(mouvement(p, a, TypeMouvement.ENTREE, 2));
        service.enregistrer(mouvement(p, b, TypeMouvement.ENTREE, 50)); // le stock des autres entrepôts ne compte pas
        assertThrows(StockInsuffisantException.class,
                () -> service.enregistrer(mouvement(p, a, TypeMouvement.SORTIE, 3)));
    }

    @Test
    void transfertDeplaceLeStockSansChangerLeTotal() {
        Produit p = nouveauProduit();
        Entrepot a = nouvelEntrepot();
        Entrepot b = nouvelEntrepot();
        service.enregistrer(mouvement(p, a, TypeMouvement.ENTREE, 10));

        service.transferer(new TransfertRequest(p.getId(), a.getId(), b.getId(), 4, null));

        assertEquals(6, stockDans(p, a));
        assertEquals(4, stockDans(p, b));
        assertEquals(10, p.getQuantite());
    }

    @Test
    void transfertVersLeMemeEntrepotEstRefuse() {
        Produit p = nouveauProduit();
        Entrepot a = nouvelEntrepot();
        service.enregistrer(mouvement(p, a, TypeMouvement.ENTREE, 10));
        assertThrows(RequeteInvalideException.class,
                () -> service.transferer(new TransfertRequest(p.getId(), a.getId(), a.getId(), 1, null)));
    }

    @Test
    void ligneSousLeSeuilDeLEntrepotEstEnAlerte() {
        Produit p = nouveauProduit();
        Entrepot e = nouvelEntrepot();
        p.setSeuilAlerte(5);
        produits.save(p);

        service.enregistrer(mouvement(p, e, TypeMouvement.ENTREE, 3));
        assertTrue(enAlerte(p, e));

        service.enregistrer(mouvement(p, e, TypeMouvement.ENTREE, 10));
        assertFalse(enAlerte(p, e));
    }

    private boolean enAlerte(Produit p, Entrepot e) {
        return stocks.findEnAlerte().stream().anyMatch(s ->
                s.getProduit().getId().equals(p.getId()) && s.getEntrepot().getId().equals(e.getId()));
    }
}
