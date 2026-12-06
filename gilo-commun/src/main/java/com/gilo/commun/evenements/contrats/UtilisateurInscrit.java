package com.gilo.commun.evenements.contrats;

import java.util.UUID;

/** Compte activé après vérification du contact. Publié par svc-utilisateurs. */
public record UtilisateurInscrit(UUID utilisateurId, String prenom, String nom, String telephone, String email,
                                 String langue) {
}
