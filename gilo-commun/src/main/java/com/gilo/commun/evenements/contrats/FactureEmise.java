package com.gilo.commun.evenements.contrats;

import java.time.LocalDate;
import java.util.UUID;

public record FactureEmise(UUID factureId, UUID logementId, UUID locataireId, String numero, String periode,
                           long montant, LocalDate dateEcheance, boolean anticipee) {
}
