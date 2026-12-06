package com.gilo.notifications.service.envoi;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.gilo.notifications.entite.Canal;

/**
 * Expéditeurs de simulation : écrivent dans les journaux au lieu d'envoyer. Dès qu'un expéditeur
 * réel du même canal est déclaré (ex. SMS via l'agrégateur retenu), il est utilisé à leur place.
 */
@Configuration
class ExpediteursJournal {

    private static final Logger LOG = LoggerFactory.getLogger("gilo.notifications.envoi");

    @Value("${gilo.notifications.journaliser-contenu:false}")
    private boolean journaliserContenu;

    @Bean
    Expediteur expediteurSms() {
        return journal(Canal.SMS);
    }

    @Bean
    Expediteur expediteurPush() {
        return journal(Canal.PUSH);
    }

    @Bean
    Expediteur expediteurEmail() {
        return journal(Canal.EMAIL);
    }

    private Expediteur journal(Canal canal) {
        return new Expediteur() {
            @Override
            public Canal canal() {
                return canal;
            }

            @Override
            public boolean simulation() {
                return true;
            }

            @Override
            public void envoyer(String destination, String titre, String message) {
                // Le contenu (qui peut contenir un code) n'est écrit qu'en développement
                LOG.info("[{}] → {} : {}{}", canal, masquer(destination), titre,
                        journaliserContenu ? " — " + message : "");
            }
        };
    }

    private static String masquer(String destination) {
        if (destination == null || destination.length() < 5) {
            return "***";
        }
        return destination.substring(0, 3) + "***" + destination.substring(destination.length() - 2);
    }
}
