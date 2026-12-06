package com.gilo.passerelle;

import java.util.UUID;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/** Donne à chaque requête un identifiant de corrélation, transmis aux services et renvoyé au client. */
@Component
class FiltreCorrelation implements GlobalFilter, Ordered {

    static final String EN_TETE = "X-Correlation-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange echange, GatewayFilterChain chaine) {
        String recu = echange.getRequest().getHeaders().getFirst(EN_TETE);
        String id = recu == null || recu.isBlank() || recu.length() > 64 ? UUID.randomUUID().toString() : recu;
        ServerHttpRequest requete = echange.getRequest().mutate().headers(h -> h.set(EN_TETE, id)).build();
        echange.getResponse().getHeaders().set(EN_TETE, id);
        return chaine.filter(echange.mutate().request(requete).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
