package com.gilo.commun.evenements;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.ReflectionUtils;

import tools.jackson.databind.ObjectMapper;

/**
 * Reçoit les événements de la file du service et les distribue aux méthodes annotées
 * {@link EcouteEvenement}. Chaque événement est traité dans une transaction qui enregistre aussi
 * son identifiant : un doublon est ignoré. En cas d'erreur, RabbitMQ retente (3 essais, voir la
 * configuration) puis envoie le message dans la file des rejets du service.
 */
@Component
@ConditionalOnProperty("gilo.evenements.file")
public class RecepteurEvenements implements SmartInitializingSingleton {

    private static final Logger LOG = LoggerFactory.getLogger(RecepteurEvenements.class);

    private record Cible(Object bean, Method methode, Class<?> type) {
    }

    private final ApplicationContext contexte;
    private final EvenementTraiteRepository traites;
    private final TransactionTemplate transaction;
    private final ObjectMapper json;
    private final Clock horloge;
    private final Map<String, Cible> cibles = new HashMap<>();

    RecepteurEvenements(ApplicationContext contexte, EvenementTraiteRepository traites, TransactionTemplate transaction,
                        ObjectMapper json, Clock horloge) {
        this.contexte = contexte;
        this.traites = traites;
        this.transaction = transaction;
        this.json = json;
        this.horloge = horloge;
    }

    @Override
    public void afterSingletonsInstantiated() {
        for (String nom : contexte.getBeanNamesForType(Object.class, false, false)) {
            Class<?> declare = contexte.getType(nom, false);
            if (declare == null || !declare.getName().startsWith("com.gilo.")) {
                continue; // seuls les beans de GILO portent des écouteurs
            }
            Object bean = contexte.getBean(nom);
            Class<?> classe = AopUtils.getTargetClass(bean);
            ReflectionUtils.doWithMethods(classe, m -> {
                EcouteEvenement a = m.getAnnotation(EcouteEvenement.class);
                if (a == null) {
                    return;
                }
                if (m.getParameterCount() != 1) {
                    throw new IllegalStateException("@EcouteEvenement attend un seul paramètre : " + m);
                }
                ReflectionUtils.makeAccessible(m);
                Class<?> type = m.getParameterTypes()[0];
                String[] types = a.types().length > 0 ? a.types() : new String[] {type.getSimpleName()};
                for (String t : types) {
                    if (cibles.putIfAbsent(t, new Cible(bean, m, type)) != null) {
                        throw new IllegalStateException("Deux écouteurs pour l'événement " + t);
                    }
                }
            });
        }
        LOG.info("Événements écoutés : {}", cibles.keySet());
    }

    @RabbitListener(queues = "${gilo.evenements.file}")
    public void recevoir(Message message) {
        String type = message.getMessageProperties().getType();
        String id = message.getMessageProperties().getMessageId();
        Cible cible = type == null ? null : cibles.get(type);
        if (cible == null || id == null) {
            LOG.warn("Événement ignoré (type {} sans écouteur ou sans identifiant)", type);
            return;
        }
        String correlation = message.getMessageProperties().getCorrelationId();
        if (correlation != null) {
            MDC.put(Correlation.CLE_MDC, correlation);
        }
        try {
            UUID uuid = UUID.fromString(id);
            Object evenement = json.readValue(new String(message.getBody(), StandardCharsets.UTF_8), cible.type());
            transaction.executeWithoutResult(s -> {
                if (traites.existsById(uuid)) {
                    LOG.debug("Événement {} déjà traité", id);
                    return;
                }
                traites.save(new EvenementTraite(uuid, type, Instant.now(horloge)));
                invoquer(cible, evenement);
            });
        } finally {
            MDC.remove(Correlation.CLE_MDC);
        }
    }

    private static void invoquer(Cible c, Object evenement) {
        try {
            c.methode().invoke(c.bean(), evenement);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) {
                throw r;
            }
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
