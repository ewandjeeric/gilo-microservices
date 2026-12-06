package com.gilo.commun.evenements.contrats;

/**
 * Code à envoyer par SMS ou e-mail (inscription, changement de contact, mot de passe oublié).
 * Le service Notifications masque le code après envoi. Publié par svc-utilisateurs.
 */
public record CodeVerificationDemande(String destinataire, boolean parEmail, String code, String langue,
                                      String objet) {
}
