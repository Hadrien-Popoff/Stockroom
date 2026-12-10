package com.example.stock.repository;

import com.example.stock.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByPseudoIgnoreCase(String pseudo);

    boolean existsByPseudoIgnoreCase(String pseudo);

    boolean existsByEntrepotId(Long entrepotId);
}
