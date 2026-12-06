package com.gilo.notifications.service;

import java.util.UUID;

/** Contact d'un utilisateur tiré de la copie locale (UtilisateurInscrit, ContactModifie). */
public record ContactLocal(UUID id, String prenom, String nom, String telephone, String email, String langue) {

    public String nomComplet() {
        return ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim();
    }
}
