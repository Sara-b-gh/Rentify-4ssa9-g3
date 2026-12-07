package com.rentify.flotte.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Sécurise Flotte avec les JWT Keycloak et les rôles du realm Rentify. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
                                "/actuator/health", "/actuator/health/**").permitAll()
                        // Appels internes sans jeton effectués par Réservation et Infractions.
                        .requestMatchers(HttpMethod.GET, "/api/vehicules/*/disponibilite",
                                "/api/vehicules/par-immatriculation/*").permitAll()
                        // Recherche du catalogue réservée aux utilisateurs connectés.
                        .requestMatchers(HttpMethod.GET, "/api/vehicules", "/api/vehicules/disponibles",
                                "/api/categories", "/api/categories/**").authenticated()
                        // Réservation/Maintenance lisent la fiche véhicule sans propager de jeton.
                        .requestMatchers(HttpMethod.GET, "/api/vehicules/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/periodes-indisponibles").permitAll()
                        // Seuls les agents et administrateurs peuvent modifier le parc.
                        .requestMatchers("/api/categories/**", "/api/vehicules/**", "/api/periodes-indisponibles/**")
                                .hasAnyRole("ADMIN", "AGENT")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
                        jwt.jwtAuthenticationConverter(convertisseur())));
        return http.build();
    }

    /** Convertit realm_access.roles en autorités Spring ROLE_*. */
    @Bean
    JwtAuthenticationConverter convertisseur() {
        Converter<Jwt, Collection<GrantedAuthority>> roles = jwt -> {
            List<GrantedAuthority> autorites = new ArrayList<>();
            Object realmAccess = jwt.getClaim("realm_access");
            if (realmAccess instanceof Map<?, ?> acces && acces.get("roles") instanceof Collection<?> liste) {
                for (Object role : liste) {
                    autorites.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            }
            return autorites;
        };
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(roles);
        return convertisseur;
    }
}
