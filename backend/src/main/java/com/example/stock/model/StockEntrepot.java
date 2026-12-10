package com.example.stock.model;

import jakarta.persistence.*;

/** Quantité d'un produit dans un entrepôt donné (une seule ligne par couple produit / entrepôt). */
@Entity
@Table(name = "stock_entrepot",
        uniqueConstraints = @UniqueConstraint(columnNames = {"produit_id", "entrepot_id"}))
public class StockEntrepot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "produit_id")
    private Produit produit;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "entrepot_id")
    private Entrepot entrepot;

    @Column(nullable = false)
    private int quantite;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Produit getProduit() { return produit; }
    public void setProduit(Produit produit) { this.produit = produit; }
    public Entrepot getEntrepot() { return entrepot; }
    public void setEntrepot(Entrepot entrepot) { this.entrepot = entrepot; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
}
