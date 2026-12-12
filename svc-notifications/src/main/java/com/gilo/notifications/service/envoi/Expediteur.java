package com.gilo.notifications.service.envoi;

import com.gilo.notifications.entite.Canal;

/**
 * Passerelle d'envoi d'un canal. Une implémentation par fournisseur (agrégateur SMS, Firebase
 * Cloud Messaging, SMTP) ; lève une exception en cas d'échec pour déclencher une nouvelle tentative.
 */
public interface Expediteur {

    Canal canal();

    void envoyer(String destination, String titre, String message);

    /** Avec le lien de la notification (ex. « facture:… ») : utile au push, ignoré par les autres canaux. */
    default void envoyer(String destination, String titre, String message, String lien) {
        envoyer(destination, titre, message);
    }

    /** Vrai pour les expéditeurs qui se contentent de journaliser (développement). */
    default boolean simulation() {
        return false;
    }
}
