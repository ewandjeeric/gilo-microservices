package com.gilo.commun.evenements.contrats;

/** Invitation à envoyer à un futur collaborateur. Publié par svc-utilisateurs. */
public record InvitationCollaborateur(String contact, String nomBailleur, String jeton, String langue) {
}
