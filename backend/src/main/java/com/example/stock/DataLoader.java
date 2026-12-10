package com.example.stock;

import com.example.stock.model.Entrepot;
import com.example.stock.model.MouvementStock;
import com.example.stock.model.Produit;
import com.example.stock.model.StockEntrepot;
import com.example.stock.repository.EntrepotRepository;
import com.example.stock.repository.MouvementStockRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.StockEntrepotRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.List;

/**
 * - Base vide : insère un jeu de données de démonstration (2 entrepôts, 5 produits).
 * - Base issue de la version mono-entrepôt : rattache le stock et l'historique existants
 *   à un entrepôt « Entrepôt principal » (une seule fois).
 */
@Configuration
public class DataLoader {

    @Bean
    CommandLineRunner initDonnees(ProduitRepository produits,
                                  EntrepotRepository entrepots,
                                  StockEntrepotRepository stocks,
                                  MouvementStockRepository mouvements) {
        return args -> {
            if (produits.count() == 0 && entrepots.count() == 0) {
                demo(produits, entrepots, stocks);
            } else {
                migrerDepuisMonoEntrepot(produits, entrepots, stocks, mouvements);
            }
        };
    }

    private void demo(ProduitRepository produits, EntrepotRepository entrepots, StockEntrepotRepository stocks) {
        Entrepot lyon = entrepots.save(entrepot("LYO", "Entrepôt de Lyon", "Lyon", "12 rue de la Logistique"));
        Entrepot paris = entrepots.save(entrepot("PAR", "Entrepôt de Paris", "Paris", "48 avenue du Commerce"));

        Produit vis = produits.save(produit("VIS-M6-50", "Vis M6 × 50 mm (boîte de 100)", "Visserie", "8.90", 240, 60));
        ligne(stocks, vis, lyon, 150);
        ligne(stocks, vis, paris, 90);

        Produit perceuse = produits.save(produit("PERC-18V", "Perceuse-visseuse 18 V", "Outillage", "129.00", 7, 5));
        ligne(stocks, perceuse, lyon, 4);
        ligne(stocks, perceuse, paris, 3);

        Produit gants = produits.save(produit("GANT-L", "Gants de manutention taille L", "Sécurité", "4.50", 3, 20));
        ligne(stocks, gants, paris, 3);

        produits.save(produit("CART-40", "Carton double cannelure 40 × 30", "Emballage", "1.20", 0, 100));

        Produit casque = produits.save(produit("CASQ-BL", "Casque de chantier blanc", "Sécurité", "11.75", 42, 15));
        ligne(stocks, casque, lyon, 30);
        ligne(stocks, casque, paris, 12);
    }

    private void migrerDepuisMonoEntrepot(ProduitRepository produits, EntrepotRepository entrepots,
                                          StockEntrepotRepository stocks, MouvementStockRepository mouvements) {
        List<Produit> avecStock = produits.findAll().stream().filter(p -> p.getQuantite() > 0).toList();
        boolean stockAMigrer = stocks.count() == 0 && !avecStock.isEmpty();
        List<MouvementStock> orphelins = mouvements.findAll().stream().filter(m -> m.getEntrepot() == null).toList();
        if (!stockAMigrer && orphelins.isEmpty()) return;

        Entrepot principal = entrepots.findAll().stream().findFirst()
                .orElseGet(() -> entrepots.save(entrepot("PRINC", "Entrepôt principal", null, null)));

        if (stockAMigrer) {
            avecStock.forEach(p -> ligne(stocks, p, principal, p.getQuantite()));
        }
        orphelins.forEach(m -> m.setEntrepot(principal));
        mouvements.saveAll(orphelins);
    }

    private Entrepot entrepot(String code, String nom, String ville, String adresse) {
        Entrepot e = new Entrepot();
        e.setCode(code);
        e.setNom(nom);
        e.setVille(ville);
        e.setAdresse(adresse);
        return e;
    }

    private void ligne(StockEntrepotRepository stocks, Produit p, Entrepot e, int quantite) {
        StockEntrepot s = new StockEntrepot();
        s.setProduit(p);
        s.setEntrepot(e);
        s.setQuantite(quantite);
        stocks.save(s);
    }

    private Produit produit(String ref, String nom, String cat, String prix, int qte, int seuil) {
        Produit p = new Produit();
        p.setReference(ref);
        p.setNom(nom);
        p.setCategorie(cat);
        p.setPrix(new BigDecimal(prix));
        p.setQuantite(qte);
        p.setSeuilAlerte(seuil);
        return p;
    }
}
