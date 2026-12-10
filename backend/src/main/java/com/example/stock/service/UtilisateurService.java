package com.example.stock.service;

import com.example.stock.exception.AccesInterditException;
import com.example.stock.exception.ConflitException;
import com.example.stock.exception.IdentifiantsInvalidesException;
import com.example.stock.exception.RequeteInvalideException;
import com.example.stock.exception.ResourceNotFoundException;
import com.example.stock.model.Entrepot;
import com.example.stock.model.Role;
import com.example.stock.model.Utilisateur;
import com.example.stock.repository.EntrepotRepository;
import com.example.stock.repository.UtilisateurRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class UtilisateurService {

    private final UtilisateurRepository utilisateurs;
    private final EntrepotRepository entrepots;
    private final PasswordEncoder encoder;

    public UtilisateurService(UtilisateurRepository utilisateurs, EntrepotRepository entrepots, PasswordEncoder encoder) {
        this.utilisateurs = utilisateurs;
        this.entrepots = entrepots;
        this.encoder = encoder;
    }

    public List<UtilisateurDto> lister() {
        return utilisateurs.findAll(Sort.by("pseudo")).stream().map(UtilisateurDto::de).toList();
    }

    @Transactional
    public UtilisateurDto creer(CreationUtilisateurRequest req) {
        String pseudo = req.pseudo().trim();
        if (pseudo.isEmpty()) {
            throw new RequeteInvalideException("Le pseudo est obligatoire.");
        }
        if (utilisateurs.existsByPseudoIgnoreCase(pseudo)) {
            throw new ConflitException("Le pseudo « " + pseudo + " » est déjà utilisé.");
        }

        Utilisateur u = new Utilisateur();
        u.setPseudo(pseudo);
        u.setMotDePasse(encoder.encode(req.motDePasse()));
        u.setRole(req.role());
        u.setEntrepot(entrepotPourRole(req.role(), req.entrepotId()));
        return UtilisateurDto.de(utilisateurs.save(u));
    }

    /**
     * Change le rôle d'un compte sans le supprimer. Un responsable ne peut pas modifier son propre rôle :
     * cela garantit qu'il reste toujours au moins un responsable.
     */
    @Transactional
    public UtilisateurDto modifierRole(Long id, ModificationUtilisateurRequest req, Long idCourant) {
        if (idCourant.equals(id)) {
            throw new ConflitException("Vous ne pouvez pas modifier votre propre rôle.");
        }
        Utilisateur u = trouver(id);
        u.setEntrepot(entrepotPourRole(req.role(), req.entrepotId()));
        u.setRole(req.role());
        return UtilisateurDto.de(utilisateurs.save(u));
    }

    /** Changement de son propre mot de passe : l'ancien est exigé. */
    @Transactional
    public Utilisateur changerMotDePasse(Long idCourant, String motDePasseActuel, String nouveauMotDePasse) {
        Utilisateur u = trouver(idCourant);
        if (!encoder.matches(motDePasseActuel, u.getMotDePasse())) {
            // 400 et non 401 : une erreur de saisie ne doit pas déconnecter l'utilisateur
            throw new RequeteInvalideException("Le mot de passe actuel est incorrect.");
        }
        definirMotDePasse(u, nouveauMotDePasse);
        return utilisateurs.save(u);
    }

    /** Un responsable peut réinitialiser le mot de passe d'un magasinier, mais pas celui d'un autre responsable. */
    @Transactional
    public void reinitialiserMotDePasse(Long id, String nouveauMotDePasse) {
        Utilisateur u = trouver(id);
        if (u.getRole() != Role.MAGASINIER) {
            throw new AccesInterditException(
                    "Vous ne pouvez réinitialiser que le mot de passe d'un magasinier. Pour le vôtre, utilisez « Mon compte ».");
        }
        definirMotDePasse(u, nouveauMotDePasse);
        utilisateurs.save(u);
    }

    @Transactional
    public void supprimer(Long id, Utilisateur courant) {
        if (courant.getId().equals(id)) {
            throw new ConflitException("Vous ne pouvez pas supprimer votre propre compte.");
        }
        utilisateurs.delete(trouver(id));
    }

    /** Vérifie les identifiants ; le même message est renvoyé que le pseudo ou le mot de passe soit faux. */
    public Utilisateur authentifier(String pseudo, String motDePasse) {
        return utilisateurs.findByPseudoIgnoreCase(pseudo.trim())
                .filter(u -> encoder.matches(motDePasse, u.getMotDePasse()))
                .orElseThrow(IdentifiantsInvalidesException::new);
    }

    /** Enregistre le nouveau mot de passe et ferme les sessions ouvertes du compte. */
    private void definirMotDePasse(Utilisateur u, String motDePasse) {
        u.setMotDePasse(encoder.encode(motDePasse));
        u.setSessionsValidesDepuis(Instant.now());
    }

    private Utilisateur trouver(Long id) {
        return utilisateurs.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable (id " + id + ")"));
    }

    /** Un magasinier a obligatoirement un entrepôt ; un responsable n'en a pas. */
    private Entrepot entrepotPourRole(Role role, Long entrepotId) {
        if (role != Role.MAGASINIER) return null;
        if (entrepotId == null) {
            throw new RequeteInvalideException("Un magasinier doit être affecté à un entrepôt.");
        }
        return entrepots.findById(entrepotId)
                .orElseThrow(() -> new ResourceNotFoundException("Entrepôt introuvable (id " + entrepotId + ")"));
    }
}
