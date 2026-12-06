package com.gilo.commun.evenements.contrats;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Rappel ou relance d'une facture non soldée. Publié sous le type RappelEcheance (J-3, jour J)
 * ou RelanceImpaye (J+3 puis tous les 7 jours).
 */
public record AlerteFacture(Type type, UUID factureId, UUID logementId, UUID locataireId, String numero,
                            String periode, long resteAPayer, LocalDate dateEcheance) {

    public enum Type { RAPPEL_AVANT, ECHEANCE_JOUR, RELANCE }

    public static final String RAPPEL = "RappelEcheance";
    public static final String RELANCE_IMPAYE = "RelanceImpaye";

    public String typeEvenement() {
        return type == Type.RELANCE ? RELANCE_IMPAYE : RAPPEL;
    }
}
