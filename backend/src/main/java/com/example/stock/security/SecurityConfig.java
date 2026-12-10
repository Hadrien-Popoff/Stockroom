package com.example.stock.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * API sans session : chaque requête porte un jeton JWT dans l'en-tête Authorization.
 * Le CSRF est désactivé car aucun cookie d'authentification n'est utilisé.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtUtilisateurConverter converter) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        // Changer son propre mot de passe : tout utilisateur connecté
                        .requestMatchers(HttpMethod.PUT, "/api/auth/mot-de-passe").authenticated()
                        // Comptes utilisateurs : responsable uniquement
                        .requestMatchers("/api/utilisateurs/**").hasRole("RESPONSABLE")
                        // Transferts entre entrepôts : responsable uniquement
                        .requestMatchers(HttpMethod.POST, "/api/mouvements/transfert").hasRole("RESPONSABLE")
                        // Entrées / sorties : tout utilisateur connecté, l'entrepôt est contrôlé dans MouvementController
                        .requestMatchers(HttpMethod.POST, "/api/mouvements").authenticated()
                        // Consultation : tout utilisateur connecté
                        .requestMatchers(HttpMethod.GET, "/api/**").authenticated()
                        // Le reste (création / modification / suppression de produits et d'entrepôts) : responsable
                        .requestMatchers("/api/**").hasRole("RESPONSABLE")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String secret) {
        byte[] cle = secret.getBytes(StandardCharsets.UTF_8);
        if (cle.length < 32) {
            throw new IllegalStateException("app.jwt.secret doit contenir au moins 32 caractères.");
        }
        return new SecretKeySpec(cle, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
    }
}
