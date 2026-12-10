package com.example.stock.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "mouvement_stock")
public class MouvementStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "produit_id")
    private Produit produit;

    // Colonne volontairement nullable : elle est ajoutée à une table qui peut déjà contenir
    // des mouvements de l'ancienne version mono-entrepôt (rattachés ensuite par DataLoader).
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "entrepot_id")
    private Entrepot entrepot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeMouvement type;

    @Column(nullable = false)
    private int quantite;

    @Column(nullable = false)
    private LocalDateTime date;

    private String commentaire;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Produit getProduit() { return produit; }
    public void setProduit(Produit produit) { this.produit = produit; }
    public Entrepot getEntrepot() { return entrepot; }
    public void setEntrepot(Entrepot entrepot) { this.entrepot = entrepot; }
    public TypeMouvement getType() { return type; }
    public void setType(TypeMouvement type) { this.type = type; }
    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
}
