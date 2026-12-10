package com.example.stock;

import com.example.stock.model.Entrepot;
import com.example.stock.model.Produit;
import com.example.stock.model.Role;
import com.example.stock.model.Utilisateur;
import com.example.stock.repository.EntrepotRepository;
import com.example.stock.repository.ProduitRepository;
import com.example.stock.repository.UtilisateurRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AutorisationTest {

    private static final String MDP = "secret123";
    private static final String AUTH = "Authorization";
    private static final MediaType JSON = MediaType.APPLICATION_JSON;

    @Autowired MockMvc mvc;
    @Autowired UtilisateurRepository utilisateurs;
    @Autowired EntrepotRepository entrepots;
    @Autowired ProduitRepository produits;
    @Autowired PasswordEncoder encoder;

    private final ObjectMapper json = new ObjectMapper();

    private Entrepot entrepot() {
        Entrepot e = new Entrepot();
        e.setCode("T-" + System.nanoTime());
        e.setNom("Entrepôt de test");
        return entrepots.save(e);
    }

    private Produit produit() {
        Produit p = new Produit();
        p.setReference("TEST-" + System.nanoTime());
        p.setNom("Produit de test");
        p.setPrix(BigDecimal.TEN);
        p.setSeuilAlerte(2);
        return produits.save(p);
    }

    private Utilisateur utilisateur(Role role, Entrepot entrepot) {
        Utilisateur u = new Utilisateur();
        u.setPseudo("test" + System.nanoTime());
        u.setMotDePasse(encoder.encode(MDP));
        u.setRole(role);
        u.setEntrepot(entrepot);
        return utilisateurs.save(u);
    }

    private String connexion(String pseudo) throws Exception {
        return connexion(pseudo, MDP);
    }

    private String connexion(String pseudo, String motDePasse) throws Exception {
        String corps = mvc.perform(post("/api/auth/login").contentType(JSON)
                        .content("{\"pseudo\":\"" + pseudo + "\",\"motDePasse\":\"" + motDePasse + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(corps).get("token").asText();
    }

    private String mouvement(Produit p, Entrepot e) {
        return """
                {"produitId": %d, "entrepotId": %d, "type": "ENTREE", "quantite": 5}
                """.formatted(p.getId(), e.getId());
    }

    // ---------- Accès et droits ----------

    @Test
    void sansJetonLAccesEstRefuse() throws Exception {
        mvc.perform(get("/api/produits")).andExpect(status().isUnauthorized());
    }

    @Test
    void mauvaisMotDePasseEstRefuse() throws Exception {
        Utilisateur u = utilisateur(Role.RESPONSABLE, null);
        mvc.perform(post("/api/auth/login").contentType(JSON)
                        .content("{\"pseudo\":\"" + u.getPseudo() + "\",\"motDePasse\":\"faux-mot-de-passe\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void magasinierNeGereQueSonEntrepot() throws Exception {
        Entrepot a = entrepot();
        Entrepot b = entrepot();
        Produit p = produit();
        String jeton = connexion(utilisateur(Role.MAGASINIER, a).getPseudo());

        mvc.perform(post("/api/mouvements").header(AUTH, jeton).contentType(JSON).content(mouvement(p, a)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/mouvements").header(AUTH, jeton).contentType(JSON).content(mouvement(p, b)))
                .andExpect(status().isForbidden());
    }

    @Test
    void magasinierNePeutNiTransfererNiGererLesComptesNiLesProduits() throws Exception {
        Entrepot a = entrepot();
        Entrepot b = entrepot();
        Produit p = produit();
        String jeton = connexion(utilisateur(Role.MAGASINIER, a).getPseudo());

        String transfert = """
                {"produitId": %d, "entrepotSourceId": %d, "entrepotDestinationId": %d, "quantite": 1}
                """.formatted(p.getId(), a.getId(), b.getId());
        mvc.perform(post("/api/mouvements/transfert").header(AUTH, jeton).contentType(JSON).content(transfert))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/utilisateurs").header(AUTH, jeton)).andExpect(status().isForbidden());
        mvc.perform(post("/api/produits").header(AUTH, jeton).contentType(JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void responsableGereTousLesEntrepotsEtCreeDesComptes() throws Exception {
        Entrepot b = entrepot();
        Produit p = produit();
        String jeton = connexion(utilisateur(Role.RESPONSABLE, null).getPseudo());

        mvc.perform(post("/api/mouvements").header(AUTH, jeton).contentType(JSON).content(mouvement(p, b)))
                .andExpect(status().isCreated());

        String pseudo = "nouveau" + System.nanoTime();
        mvc.perform(post("/api/utilisateurs").header(AUTH, jeton).contentType(JSON)
                        .content("{\"pseudo\":\"" + pseudo + "\",\"motDePasse\":\"" + MDP
                                + "\",\"role\":\"MAGASINIER\",\"entrepotId\":" + b.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.motDePasse").doesNotExist());

        connexion(pseudo); // le nouveau compte peut se connecter
    }

    // ---------- Mots de passe ----------

    @Test
    void utilisateurChangeSonPropreMotDePasse() throws Exception {
        Utilisateur u = utilisateur(Role.MAGASINIER, entrepot());
        String jeton = connexion(u.getPseudo());

        mvc.perform(put("/api/auth/mot-de-passe").header(AUTH, jeton).contentType(JSON)
                        .content("{\"motDePasseActuel\":\"" + MDP + "\",\"nouveauMotDePasse\":\"nouveau-mdp-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());

        connexion(u.getPseudo(), "nouveau-mdp-1");
        mvc.perform(post("/api/auth/login").contentType(JSON)
                        .content("{\"pseudo\":\"" + u.getPseudo() + "\",\"motDePasse\":\"" + MDP + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changerSonMotDePasseExigeLeMotDePasseActuel() throws Exception {
        String jeton = connexion(utilisateur(Role.MAGASINIER, entrepot()).getPseudo());
        mvc.perform(put("/api/auth/mot-de-passe").header(AUTH, jeton).contentType(JSON)
                        .content("{\"motDePasseActuel\":\"faux\",\"nouveauMotDePasse\":\"nouveau-mdp-1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void responsableReinitialiseLeMotDePasseDUnMagasinier() throws Exception {
        Utilisateur magasinier = utilisateur(Role.MAGASINIER, entrepot());
        String jeton = connexion(utilisateur(Role.RESPONSABLE, null).getPseudo());

        mvc.perform(put("/api/utilisateurs/" + magasinier.getId() + "/mot-de-passe").header(AUTH, jeton)
                        .contentType(JSON).content("{\"nouveauMotDePasse\":\"reinitialise-1\"}"))
                .andExpect(status().isNoContent());

        connexion(magasinier.getPseudo(), "reinitialise-1");
    }

    @Test
    void responsableNePeutPasReinitialiserLeMotDePasseDUnAutreResponsable() throws Exception {
        Utilisateur autre = utilisateur(Role.RESPONSABLE, null);
        String jeton = connexion(utilisateur(Role.RESPONSABLE, null).getPseudo());

        mvc.perform(put("/api/utilisateurs/" + autre.getId() + "/mot-de-passe").header(AUTH, jeton)
                        .contentType(JSON).content("{\"nouveauMotDePasse\":\"reinitialise-1\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void magasinierNePeutPasReinitialiserUnMotDePasse() throws Exception {
        Entrepot a = entrepot();
        Utilisateur collegue = utilisateur(Role.MAGASINIER, a);
        String jeton = connexion(utilisateur(Role.MAGASINIER, a).getPseudo());

        mvc.perform(put("/api/utilisateurs/" + collegue.getId() + "/mot-de-passe").header(AUTH, jeton)
                        .contentType(JSON).content("{\"nouveauMotDePasse\":\"reinitialise-1\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void jetonEmisAvantUnChangementDeMotDePasseEstRefuse() throws Exception {
        Utilisateur u = utilisateur(Role.RESPONSABLE, null);
        String jeton = connexion(u.getPseudo());

        u.setSessionsValidesDepuis(Instant.now().plusSeconds(60)); // simule un changement de mot de passe récent
        utilisateurs.save(u);

        mvc.perform(get("/api/produits").header(AUTH, jeton)).andExpect(status().isUnauthorized());
    }

    // ---------- Changement de rôle ----------

    @Test
    void changerLeRoleEstImmediatEtSansSuppression() throws Exception {
        Utilisateur magasinier = utilisateur(Role.MAGASINIER, entrepot());
        String jetonMagasinier = connexion(magasinier.getPseudo());
        String jetonResponsable = connexion(utilisateur(Role.RESPONSABLE, null).getPseudo());

        mvc.perform(get("/api/utilisateurs").header(AUTH, jetonMagasinier)).andExpect(status().isForbidden());

        mvc.perform(put("/api/utilisateurs/" + magasinier.getId() + "/role").header(AUTH, jetonResponsable)
                        .contentType(JSON).content("{\"role\":\"RESPONSABLE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("RESPONSABLE"));

        // Même jeton qu'avant : le nouveau rôle est pris en compte sans reconnexion
        mvc.perform(get("/api/utilisateurs").header(AUTH, jetonMagasinier)).andExpect(status().isOk());
    }

    @Test
    void devenirMagasinierExigeUnEntrepot() throws Exception {
        Utilisateur responsable = utilisateur(Role.RESPONSABLE, null);
        String jeton = connexion(utilisateur(Role.RESPONSABLE, null).getPseudo());

        mvc.perform(put("/api/utilisateurs/" + responsable.getId() + "/role").header(AUTH, jeton)
                        .contentType(JSON).content("{\"role\":\"MAGASINIER\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/utilisateurs/" + responsable.getId() + "/role").header(AUTH, jeton)
                        .contentType(JSON).content("{\"role\":\"MAGASINIER\",\"entrepotId\":" + entrepot().getId() + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MAGASINIER"));
    }

    @Test
    void responsableNePeutPasChangerSonPropreRole() throws Exception {
        Utilisateur moi = utilisateur(Role.RESPONSABLE, null);
        String jeton = connexion(moi.getPseudo());

        mvc.perform(put("/api/utilisateurs/" + moi.getId() + "/role").header(AUTH, jeton)
                        .contentType(JSON).content("{\"role\":\"MAGASINIER\",\"entrepotId\":" + entrepot().getId() + "}"))
                .andExpect(status().isConflict());
    }
}
