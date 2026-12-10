package com.example.stock.repository;

import com.example.stock.model.Produit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;

public interface ProduitRepository extends JpaRepository<Produit, Long> {

    boolean existsByReference(String reference);

    boolean existsByReferenceAndIdNot(String reference, Long id);

    long countByQuantite(int quantite);

    @Query("select coalesce(sum(p.prix * p.quantite), 0) from Produit p")
    BigDecimal valeurTotaleStock();
}
