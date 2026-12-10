package com.example.stock;

import com.example.stock.model.Role;
import com.example.stock.model.Utilisateur;
import com.example.stock.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Crée un premier compte responsable quand la base ne contient aucun utilisateur. */
@Configuration
public class AdminInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(AdminInitializer.class);

    @Bean
    CommandLineRunner creerResponsableParDefaut(UtilisateurRepository utilisateurs,
                                                PasswordEncoder encoder,
                                                @Value("${app.admin.pseudo}") String pseudo,
                                                @Value("${app.admin.mot-de-passe}") String motDePasse) {
        return args -> {
            if (utilisateurs.count() > 0) return;
            Utilisateur admin = new Utilisateur();
            admin.setPseudo(pseudo);
            admin.setMotDePasse(encoder.encode(motDePasse));
            admin.setRole(Role.RESPONSABLE);
            utilisateurs.save(admin);
            LOG.warn("Compte responsable par défaut créé (« {} »). Créez vos propres comptes puis supprimez celui-ci.", pseudo);
        };
    }
}
