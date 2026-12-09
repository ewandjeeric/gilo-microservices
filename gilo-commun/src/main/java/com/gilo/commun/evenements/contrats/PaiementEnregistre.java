package com.gilo.commun.evenements.contrats;

import java.util.UUID;

/**
 * Paiement enregistré, quel que soit le moyen (espèces, Mobile Money, virement). resteAPayer : total encore dû
 * sur les factures ouvertes du logement ; partiel : au moins une facture touchée reste non soldée.
 * moyen : nom de l'énumération (ESPECES, MOBILE_MONEY, VIREMENT) ; enregistrePar : gestionnaire qui l'a saisi ;
 * telephonePayeur : téléphone de l'occupant sans compte GILO (null si le locataire a un compte), pour le prévenir par SMS.
 */
public record PaiementEnregistre(UUID paiementId, UUID logementId, UUID locataireId, long montant,
                                 long resteAPayer, boolean partiel, String numeroRecu, String moyen,
                                 UUID enregistrePar, String nomPayeur, String telephonePayeur) {
}
