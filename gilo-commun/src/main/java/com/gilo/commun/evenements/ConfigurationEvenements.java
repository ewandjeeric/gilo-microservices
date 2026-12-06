package com.gilo.commun.evenements;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Topologie RabbitMQ commune : échange « gilo.evenements » (topic) où chaque service publie, file
 * propre au service liée aux types qu'il écoute, et file des rejets pour les messages en échec.
 */
@Configuration
@EnableScheduling
public class ConfigurationEvenements {

    public static final String ECHANGE = "gilo.evenements";
    public static final String ECHANGE_REJETS = "gilo.rejets";

    @Bean
    TopicExchange echangeEvenements() {
        return new TopicExchange(ECHANGE, true, false);
    }

    @Bean
    DirectExchange echangeRejets() {
        return new DirectExchange(ECHANGE_REJETS, true, false);
    }

    /**
     * File du service et ses liaisons. gilo.evenements.abonnements liste les clés écoutées
     * (ex. logements.LogementCree, ou logements.* pour tout un service).
     */
    @Bean
    Declarables fileDuService(@Value("${gilo.evenements.file:}") String file,
                              @Value("${gilo.evenements.abonnements:}") List<String> abonnements) {
        if (file.isBlank()) {
            return new Declarables();
        }
        Queue principale = QueueBuilder.durable(file)
                .withArguments(Map.of("x-dead-letter-exchange", ECHANGE_REJETS, "x-dead-letter-routing-key", file))
                .build();
        Queue rejets = QueueBuilder.durable(file + ".rejets").build();
        List<org.springframework.amqp.core.Declarable> d = new ArrayList<>(List.of(principale, rejets,
                BindingBuilder.bind(rejets).to(echangeRejets()).with(file)));
        for (String cle : abonnements) {
            if (!cle.isBlank()) {
                Binding b = BindingBuilder.bind(principale).to(echangeEvenements()).with(cle.trim());
                d.add(b);
            }
        }
        return new Declarables(d);
    }
}
