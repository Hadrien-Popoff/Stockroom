package com.example.stock.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "utilisateur")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String pseudo;

    /** Empreinte BCrypt du mot de passe, jamais le mot de passe lui-même. */
    @JsonIgnore
    @Column(nullable = false)
    private String motDePasse;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    /** Entrepôt d'affectation : obligatoire pour un magasinier, vide pour un responsable. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "entrepot_id")
    private Entrepot entrepot;

    /**
     * Les jetons émis avant cette date sont refusés. Mise à jour à chaque changement ou réinitialisation
     * du mot de passe, ce qui ferme les sessions ouvertes du compte.
     */
    private Instant sessionsValidesDepuis;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPseudo() { return pseudo; }
    public void setPseudo(String pseudo) { this.pseudo = pseudo; }
    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Instant getSessionsValidesDepuis() { return sessionsValidesDepuis; }
    public void setSessionsValidesDepuis(Instant sessionsValidesDepuis) { this.sessionsValidesDepuis = sessionsValidesDepuis; }
    public Entrepot getEntrepot() { return entrepot; }
    public void setEntrepot(Entrepot entrepot) { this.entrepot = entrepot; }
}
