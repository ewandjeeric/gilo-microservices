package com.gilo.facturation.service;

import com.gilo.facturation.entite.Facture;
import com.gilo.facturation.entite.Paiement;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.facturation.entite.StatutFacture;
import com.gilo.facturation.pdf.DocumentsPdf;
import com.gilo.facturation.service.LogementResume;
import com.gilo.facturation.service.LogementsLocaux;
import com.gilo.facturation.service.AnnuaireLocal;
import com.gilo.facturation.service.ContactLocal;

/** PDF des factures, reçus et quittances, avec les mêmes droits d'accès que la consultation. */
@Service
public class DocumentsService {

    private final FactureService factures;
    private final PaiementService paiements;
    private final LogementsLocaux logements;
    private final AnnuaireLocal annuaire;
    private final DocumentsPdf pdf;

    DocumentsService(FactureService factures, PaiementService paiements, LogementsLocaux logements, AnnuaireLocal annuaire,
                     DocumentsPdf pdf) {
        this.factures = factures;
        this.paiements = paiements;
        this.logements = logements;
        this.annuaire = annuaire;
        this.pdf = pdf;
    }

    @Transactional(readOnly = true)
    public byte[] facture(UUID factureId, UUID utilisateurId) {
        Facture f = factures.consulter(factureId, utilisateurId);
        LogementResume l = logements.logement(f.getLogementId());
        return pdf.facture(f.getNumero(), f.getDateEmission(), f.getDateEcheance(), bailleur(l),
                destinataire(f.getLocataireId(), f.getDestinataire()), designation(l), f.getPeriodeLibelle(),
                f.getMontantDu(), f.getMontantPaye(), libelle(f.getStatut()), l.devise());
    }

    @Transactional(readOnly = true)
    public byte[] quittance(UUID factureId, UUID utilisateurId) {
        Facture f = factures.consulter(factureId, utilisateurId);
        if (f.getStatut() != StatutFacture.PAYEE) {
            throw new RegleMetierException("La quittance n'est disponible qu'une fois la facture entièrement payée");
        }
        LogementResume l = logements.logement(f.getLogementId());
        return pdf.quittance(f.getNumero(), f.getSoldeeLe(), bailleur(l),
                destinataire(f.getLocataireId(), f.getDestinataire()), designation(l), f.getPeriodeLibelle(),
                f.getMontantDu(), l.devise());
    }

    @Transactional(readOnly = true)
    public byte[] recu(UUID paiementId, UUID utilisateurId) {
        Paiement p = paiements.consulter(paiementId, utilisateurId);
        LogementResume l = logements.logement(p.getLogementId());
        return pdf.recu(p.getNumeroRecu(), p.getDatePaiement(), libelle(p.getMoyen()), bailleur(l),
                destinataire(p.getLocataireId(), p.getNomPayeur()), designation(l),
                p.getAffectations().stream().map(a -> new DocumentsPdf.Ligne(
                        "Facture " + a.getNumeroFacture() + " — " + a.getPeriodeLibelle(), a.getMontant())).toList(),
                p.getMontant(), p.getStatut() == Paiement.Statut.ANNULE, l.devise());
    }

    private DocumentsPdf.Partie bailleur(LogementResume l) {
        return annuaire.contact(l.bailleurId())
                .map(c -> new DocumentsPdf.Partie(c.nomComplet(), c.telephone(), null))
                .orElse(new DocumentsPdf.Partie("Bailleur", null, null));
    }

    private DocumentsPdf.Partie destinataire(UUID locataireId, String nomSaisi) {
        ContactLocal c = locataireId == null ? null : annuaire.contact(locataireId).orElse(null);
        return c == null ? new DocumentsPdf.Partie(nomSaisi, null, null)
                : new DocumentsPdf.Partie(c.nomComplet(), c.telephone(), null);
    }

    private static String designation(LogementResume l) {
        return l.nom() + ", " + l.quartier() + ", " + l.ville();
    }

    /** Statut lisible sur le PDF (et non le nom technique, ex. PARTIELLEMENT_PAYEE). */
    private static String libelle(StatutFacture s) {
        return switch (s) {
            case EMISE -> "Émise";
            case PARTIELLEMENT_PAYEE -> "Partiellement payée";
            case EN_RETARD -> "En retard";
            case PAYEE -> "Payée";
            case ANNULEE -> "Annulée";
        };
    }

    private static String libelle(Paiement.Moyen m) {
        return switch (m) {
            case ESPECES -> "Espèces";
            case MOBILE_MONEY -> "Mobile Money";
            case VIREMENT -> "Virement";
        };
    }
}
