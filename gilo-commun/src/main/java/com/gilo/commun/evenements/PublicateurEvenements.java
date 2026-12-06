package com.gilo.commun.evenements;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

/**
 * Point d'entrée unique pour publier un événement. L'événement est enregistré dans la table
 * outbox de la transaction en cours ; le {@link RelaisEvenements} le transmet ensuite à RabbitMQ.
 * Le type est le nom simple de la classe (ex. LogementCree), la clé de routage
 * « service.Type » (ex. logements.LogementCree).
 */
@Component
public class PublicateurEvenements {

    private final EvenementSortantRepository sortants;
    private final ObjectMapper json;
    private final Clock horloge;
    private final String service;

    PublicateurEvenements(EvenementSortantRepository sortants, ObjectMapper json, Clock horloge,
                          @Value("${gilo.evenements.service}") String service) {
        this.sortants = sortants;
        this.json = json;
        this.horloge = horloge;
        this.service = service;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publier(Object evenement) {
        publier(evenement.getClass().getSimpleName(), evenement);
    }

    /** Publication sous un type explicite (un même enregistrement peut porter plusieurs types). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void publier(String type, Object evenement) {
        sortants.save(new EvenementSortant(type, service + "." + type, json.writeValueAsString(evenement),
                MDC.get(Correlation.CLE_MDC), Instant.now(horloge)));
    }
}
