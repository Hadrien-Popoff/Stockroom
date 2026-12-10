package com.example.stock.repository;

import com.example.stock.model.StockEntrepot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StockEntrepotRepository extends JpaRepository<StockEntrepot, Long> {

    Optional<StockEntrepot> findByProduitIdAndEntrepotId(Long produitId, Long entrepotId);

    List<StockEntrepot> findByEntrepotIdOrderByProduitNomAsc(Long entrepotId);

    List<StockEntrepot> findAllByOrderByEntrepotNomAscProduitNomAsc();

    void deleteByProduitId(Long produitId);

    void deleteByEntrepotId(Long entrepotId);

    @Query("select coalesce(sum(s.quantite), 0L) from StockEntrepot s where s.entrepot.id = :id")
    Long quantiteTotale(@Param("id") Long entrepotId);

    /** Lignes de stock dont la quantité dans l'entrepôt est au seuil d'alerte du produit, ou en dessous. */
    @Query("select s from StockEntrepot s where s.quantite <= s.produit.seuilAlerte "
            + "order by s.entrepot.nom asc, s.quantite asc, s.produit.nom asc")
    List<StockEntrepot> findEnAlerte();
}
