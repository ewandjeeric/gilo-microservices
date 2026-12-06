package com.gilo.facturation.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.gilo.facturation.entite.StatutFacture;
import com.gilo.facturation.entite.Facture;
import com.gilo.facturation.entite.Paiement;

/** Représentations JSON des factures et paiements. */
final class Vues {

    private Vues() {
    }

    record FactureVue(UUID id, String numero, UUID logementId, String destinataire, String periode,
                      LocalDate periodeDebut, LocalDate dateEmission, LocalDate dateEcheance, long montantDu,
                      long montantPaye, long resteAPayer, StatutFacture statut, boolean anticipee,
                      boolean quittanceDisponible, String motifAnnulation) {
        static FactureVue de(Facture f) {
            return new FactureVue(f.getId(), f.getNumero(), f.getLogementId(), f.getDestinataire(),
                    f.getPeriodeLibelle(), f.getPeriodeDebut(), f.getDateEmission(), f.getDateEcheance(),
                    f.getMontantDu(), f.getMontantPaye(), f.resteAPayer(), f.getStatut(), f.isAnticipee(),
                    f.getStatut() == StatutFacture.PAYEE, f.getMotifAnnulation());
        }
    }

    record AffectationVue(UUID factureId, String numeroFacture, String periode, long montant) {
    }

    record PaiementVue(UUID id, String numeroRecu, UUID logementId, long montant, LocalDate date,
                       Paiement.Moyen moyen, Paiement.Statut statut, String nomPayeur, String note,
                       Instant enregistreLe, List<AffectationVue> affectations, String motifAnnulation) {
        static PaiementVue de(Paiement p) {
            return new PaiementVue(p.getId(), p.getNumeroRecu(), p.getLogementId(), p.getMontant(),
                    p.getDatePaiement(), p.getMoyen(), p.getStatut(), p.getNomPayeur(), p.getNote(),
                    p.getEnregistreLe(), p.getAffectations().stream().map(a -> new AffectationVue(a.getFactureId(),
                            a.getNumeroFacture(), a.getPeriodeLibelle(), a.getMontant())).toList(),
                    p.getMotifAnnulation());
        }
    }

    record Annulation(@jakarta.validation.constraints.NotBlank String motif) {
    }
}
