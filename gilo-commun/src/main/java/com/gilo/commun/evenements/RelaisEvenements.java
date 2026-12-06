package com.gilo.commun.evenements;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

/**
 * Relais de la table outbox vers RabbitMQ, chaque seconde. Un événement dont l'envoi échoue reste
 * en attente et sera retenté ; les consommateurs étant idempotents, un double envoi est sans effet.
 */
@Component
public class RelaisEvenements {

    private static final Logger LOG = LoggerFactory.getLogger(RelaisEvenements.class);

    private final EvenementSortantRepository sortants;
    private final EvenementTraiteRepository traites;
    private final RabbitTemplate rabbit;
    private final Clock horloge;

    RelaisEvenements(EvenementSortantRepository sortants, EvenementTraiteRepository traites, RabbitTemplate rabbit,
                     Clock horloge) {
        this.sortants = sortants;
        this.traites = traites;
        this.rabbit = rabbit;
        this.horloge = horloge;
    }

    @Scheduled(fixedDelayString = "${gilo.evenements.relais-ms:1000}")
    @Transactional
    public void relayer() {
        for (EvenementSortant e : sortants.enAttente()) {
            try {
                MessageProperties p = new MessageProperties();
                p.setMessageId(e.getId().toString());
                p.setType(e.getType());
                p.setContentType(MessageProperties.CONTENT_TYPE_JSON);
                p.setContentEncoding("UTF-8");
                p.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                p.setTimestamp(java.util.Date.from(e.getCreeLe()));
                if (e.getCorrelation() != null) {
                    p.setCorrelationId(e.getCorrelation());
                }
                rabbit.send(ConfigurationEvenements.ECHANGE, e.getCleRoutage(),
                        new Message(e.getContenu().getBytes(StandardCharsets.UTF_8), p));
                e.publie(Instant.now(horloge));
            } catch (RuntimeException ex) {
                e.echec(ex.getMessage());
                LOG.warn("Publication différée de {} ({}) : {}", e.getType(), e.getId(), ex.getMessage());
                break; // courtier indisponible : inutile d'insister sur le reste du lot
            }
        }
    }

    /** Ménage nocturne : événements publiés et identifiants traités de plus de 7 jours. */
    @Scheduled(cron = "0 15 3 * * *", zone = "${gilo.fuseau:Africa/Douala}")
    @Transactional
    public void purger() {
        Instant avant = Instant.now(horloge).minus(Duration.ofDays(7));
        int s = sortants.purgerPubliesAvant(avant);
        int t = traites.purgerAvant(avant);
        LOG.info("Purge des événements : {} publiés, {} traités", s, t);
    }
}
