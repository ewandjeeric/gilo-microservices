package com.gilo.commun.evenements.contrats;

import java.util.UUID;

public record PaiementAnnule(UUID paiementId, UUID logementId, UUID locataireId, long montant, String motif) {
}
