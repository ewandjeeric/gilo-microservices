package com.gilo.passerelle;

import java.net.InetSocketAddress;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Limite de débit par adresse IP (seau à jetons en mémoire) : stricte sur /api/v1/auth/**
 * (connexion, codes SMS), plus large ailleurs. Avec plusieurs exemplaires de la passerelle, la
 * limite s'applique par exemplaire ; un stockage partagé (Redis) pourra la rendre globale.
 */
@Component
@EnableScheduling
class LimiteDebit implements GlobalFilter, Ordered {

    private static final class Seau {
        double jetons;
        long derniereMs;

        Seau(double capacite, long maintenant) {
            this.jetons = capacite;
            this.derniereMs = maintenant;
        }
    }

    private final Map<String, Seau> seaux = new ConcurrentHashMap<>();
    private final Clock horloge = Clock.systemUTC();
    private final int parMinuteAuth;
    private final int parSecondeApi;

    LimiteDebit(@Value("${gilo.limites.auth-par-minute:10}") int parMinuteAuth,
                @Value("${gilo.limites.api-par-seconde:20}") int parSecondeApi) {
        this.parMinuteAuth = parMinuteAuth;
        this.parSecondeApi = parSecondeApi;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange echange, GatewayFilterChain chaine) {
        String chemin = echange.getRequest().getPath().value();
        boolean auth = chemin.startsWith("/api/v1/auth/");
        String cle = (auth ? "auth:" : "api:") + client(echange);
        double capacite = auth ? parMinuteAuth : parSecondeApi * 2.0;
        double parMs = auth ? parMinuteAuth / 60_000.0 : parSecondeApi / 1000.0;
        if (!prendre(cle, capacite, parMs)) {
            echange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            echange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
            echange.getResponse().getHeaders().set("Retry-After", auth ? "60" : "1");
            byte[] corps = "{\"title\":\"Trop de demandes\",\"status\":429,\"detail\":\"Réessayez dans quelques instants.\"}"
                    .getBytes(java.nio.charset.StandardCharsets.UTF_8);
            return echange.getResponse().writeWith(Mono.just(echange.getResponse().bufferFactory().wrap(corps)));
        }
        return chaine.filter(echange);
    }

    private boolean prendre(String cle, double capacite, double parMs) {
        long maintenant = horloge.millis();
        Seau s = seaux.computeIfAbsent(cle, k -> new Seau(capacite, maintenant));
        synchronized (s) {
            s.jetons = Math.min(capacite, s.jetons + (maintenant - s.derniereMs) * parMs);
            s.derniereMs = maintenant;
            if (s.jetons < 1) {
                return false;
            }
            s.jetons -= 1;
            return true;
        }
    }

    /** Adresse du client : première adresse de X-Forwarded-For (posée par Nginx), sinon l'adresse distante. */
    private static String client(ServerWebExchange echange) {
        String transmis = echange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (transmis != null && !transmis.isBlank()) {
            return transmis.split(",")[0].trim();
        }
        InetSocketAddress a = echange.getRequest().getRemoteAddress();
        return a == null ? "inconnu" : a.getAddress().getHostAddress();
    }

    /** Oublie les clients inactifs pour borner la mémoire. */
    @Scheduled(fixedDelay = 300_000)
    void purger() {
        long limite = horloge.millis() - 600_000;
        seaux.entrySet().removeIf(e -> e.getValue().derniereMs < limite);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
