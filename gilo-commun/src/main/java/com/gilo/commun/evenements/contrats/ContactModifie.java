package com.gilo.commun.evenements.contrats;

import java.util.UUID;

/** Nom, téléphone, e-mail ou langue modifiés. État complet, à appliquer tel quel. Publié par svc-utilisateurs. */
public record ContactModifie(UUID utilisateurId, String prenom, String nom, String telephone, String email,
                             String langue) {
}
