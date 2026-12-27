package com.rentify.gateway;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.loadbalancer.reactive.ReactorLoadBalancerExchangeFilterFunction;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Pour un CLIENT, ajoute l'en-tête X-Client-Id (son id dans le service Utilisateurs).
 * Les services s'en servent pour ne lui montrer que SES données.
 * L'en-tête envoyé par le navigateur est toujours supprimé : impossible de le falsifier via le Gateway.
 */
@Component
public class IdentiteClientFilter implements GlobalFilter, Ordered {

    static final String ENTETE = "X-Client-Id";

    private final WebClient utilisateurs;

    public IdentiteClientFilter(GatewayProperties props,
                                ObjectProvider<ReactorLoadBalancerExchangeFilterFunction> equilibreur) {
        WebClient.Builder builder = WebClient.builder();
        String url = props.getServices().get("utilisateurs");
        if (url.startsWith("lb://")) {                    // profil eureka : résolution par nom logique
            builder.filter(equilibreur.getObject());
            url = "http://" + url.substring(5);
        }
        this.utilisateurs = builder.baseUrl(url).build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerWebExchange propre = exchange.mutate()
                .request(r -> r.headers(h -> h.remove(ENTETE)))
                .build();
        return propre.getPrincipal()
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .filter(t -> t.getAuthorities().stream().noneMatch(a ->
                        a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_AGENT")))
                .flatMap(t -> idDuClient(t.getToken().getTokenValue())
                        .map(id -> propre.mutate().request(r -> r.header(ENTETE, id)).build()))
                .defaultIfEmpty(propre)                   // public ou personnel : aucun filtrage
                .flatMap(chain::filter);
    }

    /** Appel du service Utilisateurs avec le token du client. En cas d'échec on refuse (jamais d'accès non filtré). */
    private Mono<String> idDuClient(String token) {
        return utilisateurs.get().uri("/api/utilisateurs/moi")
                .headers(h -> h.setBearerAuth(token))
                .retrieve()
                .bodyToMono(Map.class)
                .map(m -> String.valueOf(m.get("id")))
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN, "Profil introuvable")))
                .onErrorMap(e -> !(e instanceof ResponseStatusException),
                        e -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service Utilisateurs indisponible"));
    }

    @Override
    public int getOrder() {
        return -2;   // avant le routage
    }
}
