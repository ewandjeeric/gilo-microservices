package com.gilo.facturation.domaine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Répartition d'un paiement sur des factures ouvertes, dans l'ordre fourni (la plus ancienne
 * d'abord). Le paiement peut être partiel : la dernière facture touchée garde un reste à payer.
 * Ce qui dépasse le total dû est renvoyé comme excédent, à imputer sur des factures émises
 * par anticipation. Règle pure, sans dépendance au framework.
 */
public final class Imputation {

    public record FactureOuverte(UUID id, long resteAPayer) {
    }

    public record Affectation(UUID factureId, long montant, boolean soldee) {
    }

    public record Resultat(List<Affectation> affectations, long excedent) {
    }

    private Imputation() {
    }

    public static Resultat repartir(long montant, List<FactureOuverte> facturesDansLOrdre) {
        if (montant <= 0) {
            throw new IllegalArgumentException("Le montant du paiement doit être positif");
        }
        List<Affectation> affectations = new ArrayList<>();
        long restant = montant;
        for (FactureOuverte f : facturesDansLOrdre) {
            if (restant == 0) {
                break;
            }
            if (f.resteAPayer() <= 0) {
                continue;
            }
            long part = Math.min(restant, f.resteAPayer());
            affectations.add(new Affectation(f.id(), part, part == f.resteAPayer()));
            restant -= part;
        }
        return new Resultat(List.copyOf(affectations), restant);
    }
}
