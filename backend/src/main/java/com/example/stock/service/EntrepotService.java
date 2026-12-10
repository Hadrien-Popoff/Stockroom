package com.example.stock.service;

import com.example.stock.exception.ConflitException;
import com.example.stock.exception.ResourceNotFoundException;
import com.example.stock.model.Entrepot;
import com.example.stock.repository.EntrepotRepository;
import com.example.stock.repository.MouvementStockRepository;
import com.example.stock.repository.StockEntrepotRepository;
import com.example.stock.repository.UtilisateurRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class EntrepotService {

    private final EntrepotRepository repository;
    private final StockEntrepotRepository stocks;
    private final MouvementStockRepository mouvements;
    private final UtilisateurRepository utilisateurs;

    public EntrepotService(EntrepotRepository repository,
                           StockEntrepotRepository stocks,
                           MouvementStockRepository mouvements,
                           UtilisateurRepository utilisateurs) {
        this.repository = repository;
        this.stocks = stocks;
        this.mouvements = mouvements;
        this.utilisateurs = utilisateurs;
    }

    public List<Entrepot> lister() {
        return repository.findAll(Sort.by("nom"));
    }

    public Entrepot trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entrepôt introuvable (id " + id + ")"));
    }

    @Transactional
    public Entrepot creer(Entrepot entrepot) {
        if (repository.existsByCode(entrepot.getCode())) {
            throw new ConflitException("Le code « " + entrepot.getCode() + " » est déjà utilisé par un autre entrepôt.");
        }
        entrepot.setId(null);
        return repository.save(entrepot);
    }

    @Transactional
    public Entrepot modifier(Long id, Entrepot donnees) {
        Entrepot existant = trouver(id);
        if (repository.existsByCodeAndIdNot(donnees.getCode(), id)) {
            throw new ConflitException("Le code « " + donnees.getCode() + " » est déjà utilisé par un autre entrepôt.");
        }
        existant.setCode(donnees.getCode());
        existant.setNom(donnees.getNom());
        existant.setVille(donnees.getVille());
        existant.setAdresse(donnees.getAdresse());
        return repository.save(existant);
    }

    @Transactional
    public void supprimer(Long id) {
        Entrepot entrepot = trouver(id);

        long unites = stocks.quantiteTotale(id);
        if (unites > 0) {
            throw new ConflitException("Cet entrepôt contient encore " + unites
                    + " unité(s) : transférez ou sortez le stock avant de le supprimer.");
        }
        if (mouvements.existsByEntrepotId(id)) {
            throw new ConflitException("Cet entrepôt a un historique de mouvements : il ne peut pas être supprimé.");
        }
        if (utilisateurs.existsByEntrepotId(id)) {
            throw new ConflitException("Des magasiniers sont affectés à cet entrepôt : supprimez ces comptes d'abord.");
        }
        stocks.deleteByEntrepotId(id);
        repository.delete(entrepot);
    }
}
