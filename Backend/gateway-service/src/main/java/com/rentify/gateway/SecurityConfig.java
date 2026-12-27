package com.rentify.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Sécurité centralisée : tout passe par le Gateway, c'est donc ici qu'on décide QUI peut appeler QUOI.
 * Les règles sont lues dans l'ordre : la première qui correspond l'emporte.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String[] PERSONNEL = {"ADMIN", "AGENT"};

    @Bean
    SecurityWebFilterChain filtreSecurite(ServerHttpSecurity http) {
        http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)          // API sans session
            .cors(Customizer.withDefaults())
            .authorizeExchange(a -> a
                // ---------- Public : Swagger, santé, connexion, inscription ----------
                .pathMatchers(HttpMethod.OPTIONS).permitAll()
                .pathMatchers("/", "/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
                        "/v3/api-docs/**", "/*/v3/api-docs/**", "/actuator/health").permitAll()
                .pathMatchers(HttpMethod.POST, "/utilisateurs/api/auth/login",
                        "/utilisateurs/api/utilisateurs/inscription").permitAll()
                .pathMatchers(HttpMethod.GET, "/utilisateurs/api/utilisateurs/moi").authenticated()

                // ---------- Suppressions : ADMIN (sauf annuler une réservation) ----------
                .pathMatchers(HttpMethod.DELETE, "/reservations/api/reservations/*").authenticated()
                .pathMatchers(HttpMethod.DELETE, "/**").hasRole("ADMIN")

                // ---------- Catalogue : seul l'ADMIN le modifie ----------
                .pathMatchers(HttpMethod.POST, "/flotte/api/categories/**", "/flotte/api/vehicules/**").hasRole("ADMIN")
                .pathMatchers(HttpMethod.PUT, "/flotte/api/categories/**", "/flotte/api/vehicules/**").hasRole("ADMIN")

                // ---------- Ce qu'un CLIENT peut faire (les données sont filtrées par les services) ----------
                .pathMatchers("/contrats/api/contrats/actif", "/facturation/api/factures/resume").hasAnyRole(PERSONNEL)
                .pathMatchers(HttpMethod.GET,
                        "/flotte/api/categories/**", "/flotte/api/vehicules", "/flotte/api/vehicules/*",
                        "/reservations/api/reservations", "/reservations/api/reservations/*",
                        "/contrats/api/contrats", "/contrats/api/contrats/*",
                        "/facturation/api/factures", "/facturation/api/factures/*",
                        "/facturation/api/factures/*/reste", "/facturation/api/paiements/par-facture/*",
                        "/infractions/api/infractions",                 // ses infractions seulement
                        "/notifications/api/notifications").authenticated()
                .pathMatchers(HttpMethod.POST, "/reservations/api/reservations",
                        "/facturation/api/paiements").authenticated()
                .pathMatchers(HttpMethod.PUT, "/reservations/api/reservations/*").authenticated()

                // ---------- Tout le reste (contrats, factures, maintenance, infractions...) ----------
                .anyExchange().hasAnyRole(PERSONNEL))
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(convertisseur())));
        return http.build();
    }

    /** Rôles Keycloak (realm_access.roles) -> autorités Spring ROLE_CLIENT, ROLE_AGENT, ROLE_ADMIN. */
    private ReactiveJwtAuthenticationConverterAdapter convertisseur() {
        Converter<Jwt, Collection<GrantedAuthority>> roles = jwt -> {
            List<GrantedAuthority> autorites = new ArrayList<>();
            Object acces = jwt.getClaim("realm_access");
            if (acces instanceof Map<?, ?> m && m.get("roles") instanceof Collection<?> liste) {
                liste.forEach(r -> autorites.add(new SimpleGrantedAuthority("ROLE_" + r)));
            }
            return autorites;
        };
        JwtAuthenticationConverter c = new JwtAuthenticationConverter();
        c.setJwtGrantedAuthoritiesConverter(roles);
        return new ReactiveJwtAuthenticationConverterAdapter(c);
    }

    /** CORS : autorise le frontend Angular, y compris sur les réponses 401 / 403. */
    @Bean
    CorsConfigurationSource sourceCors() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOriginPatterns(List.of("http://localhost:*"));
        cors.setAllowedMethods(List.of("*"));
        cors.setAllowedHeaders(List.of("*"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
}
