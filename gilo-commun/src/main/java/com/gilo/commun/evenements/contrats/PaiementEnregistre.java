package com.gilo.commun.evenements.contrats;

import java.util.UUID;

/**
 * Paiement enregistré. resteAPayer : total encore dû sur les factures ouvertes du logement ;
 * partiel : au moins une facture touchée reste non soldée.
 */
public record PaiementEnregistre(UUID paiementId, UUID logementId, UUID locataireId, long montant,
                                 long resteAPayer, boolean partiel, String numeroRecu) {
}
