package com.example.stock.security;

import com.example.stock.model.Utilisateur;
import com.example.stock.repository.UtilisateurRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Transforme un jeton valide en utilisateur connecté en relisant le compte en base :
 * un compte supprimé est refusé immédiatement, et un changement de rôle ou d'entrepôt est pris en compte sans reconnexion.
 */
@Component
public class JwtUtilisateurConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UtilisateurRepository utilisateurs;

    public JwtUtilisateurConverter(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Utilisateur u = utilisateurs.findByPseudoIgnoreCase(jwt.getSubject())
                .orElseThrow(() -> new BadCredentialsException("Compte inconnu ou supprimé"));
        Instant valideDepuis = u.getSessionsValidesDepuis();
        Instant emisLe = jwt.getIssuedAt();
        if (valideDepuis != null && emisLe != null && emisLe.isBefore(valideDepuis.truncatedTo(ChronoUnit.SECONDS))) {
            throw new BadCredentialsException("Session fermée : le mot de passe a été modifié");
        }
        return new UsernamePasswordAuthenticationToken(
                u, jwt.getTokenValue(), List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())));
    }
}
