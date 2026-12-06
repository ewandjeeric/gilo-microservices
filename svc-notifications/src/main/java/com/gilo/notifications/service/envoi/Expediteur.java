package com.gilo.notifications.service.envoi;

import com.gilo.notifications.entite.Canal;

/**
 * Passerelle d'envoi d'un canal. Une implémentation par fournisseur (agrégateur SMS, Firebase
 * Cloud Messaging, SMTP) ; lève une exception en cas d'échec pour déclencher une nouvelle tentative.
 */
public interface Expediteur {

    Canal canal();

    void envoyer(String destination, String titre, String message);

    /** Vrai pour les expéditeurs qui se contentent de journaliser (développement). */
    default boolean simulation() {
        return false;
    }
}
