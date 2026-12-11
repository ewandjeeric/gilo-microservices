package com.gilo.facturation.service;

import com.gilo.facturation.entite.AffectationPaiement;
import com.gilo.facturation.entite.Facture;
import com.gilo.facturation.entite.Paiement;
import com.gilo.facturation.repository.FactureRepository;
import com.gilo.facturation.repository.PaiementRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.gilo.commun.evenements.PublicateurEvenements;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.journal.Journal;
import com.gilo.commun.evenements.contrats.PaiementAnnule;
import com.gilo.commun.evenements.contrats.PaiementEnregistre;
import com.gilo.facturation.entite.StatutFacture;
import com.gilo.facturation.domaine.Imputation;
import com.gilo.facturation.service.LocationResume;
import com.gilo.facturation.service.LogementResume;
import com.gilo.facturation.service.LogementsLocaux;

/**
 * Enregistrement d'un paiement (UC-03) : total, partiel ou d'avance, avec ou sans locataire
 * associé. Le montant est imputé sur les factures choisies puis sur les plus anciennes ; ce qui
 * dépasse le total dû génère des factures émises par anticipation.
 */
@Service
public class PaiementService {

    public record Saisie(long montant, LocalDate date, Paiement.Moyen moyen, String nomPayeur, String note,
                         List<UUID> factures) {
    }

    static final Set<StatutFacture> OUVERTES =
            EnumSet.of(StatutFacture.EMISE, StatutFacture.PARTIELLEMENT_PAYEE, StatutFacture.EN_RETARD);

    private final PaiementRepository paiements;
    private final FactureRepository factures;
    private final EmissionService emission;
    private final ProprietesFacturation proprietes;
    private final LogementsLocaux logements;
    private final Numerotation numerotation;
    private final PublicateurEvenements evenements;
    private final Journal journal;
    private final Clock horloge;

    PaiementService(PaiementRepository paiements, FactureRepository factures, EmissionService emission,
                    ProprietesFacturation proprietes, LogementsLocaux logements, Numerotation numerotation,
                    PublicateurEvenements evenements, Journal journal, Clock horloge) {
        this.paiements = paiements;
        this.factures = factures;
        this.emission = emission;
        this.proprietes = proprietes;
        this.logements = logements;
        this.numerotation = numerotation;
        this.evenements = evenements;
        this.journal = journal;
        this.horloge = horloge;
    }

    @Transactional
    public Paiement enregistrer(UUID logementId, UUID utilisateurId, Saisie s) {
        logements.verifierGestion(logementId, utilisateurId);
        LogementResume logement = logements.logement(logementId);
        LocalDate aujourdhui = LocalDate.now(horloge);
        if (s.montant() <= 0) {
            throw new RegleMetierException("Le montant doit être positif");
        }
        if (s.moyen() == null) {
            throw new RegleMetierException("Le moyen de paiement est obligatoire");
        }
        LocalDate date = s.date() == null ? aujourdhui : s.date();
        if (date.isAfter(aujourdhui)) {
            throw new RegleMetierException("La date du paiement ne peut pas être dans le futur");
        }
        LocationResume location = logements.locationActive(logementId).orElse(null);
        // Paiement sans locataire associé : le nom de la personne qui paie est obligatoire
        String payeur = s.nomPayeur() != null && !s.nomPayeur().isBlank() ? s.nomPayeur().trim()
                : location != null ? location.destinataire() : null;
        if (payeur == null) {
            throw new RegleMetierException("Aucun locataire n'est associé : indiquez le nom de la personne qui paie");
        }

        // Verrou pessimiste : deux paiements simultanés ne peuvent pas solder deux fois la même facture
        List<Facture> ouvertes = factures.ouvertesPourMiseAJour(logementId, OUVERTES);
        List<Facture> ordre = ordonner(ouvertes, s.factures());

        Paiement p = new Paiement(logementId, location == null ? null : location.id(),
                location == null ? null : location.locataireId(), s.montant(), date, s.moyen(), payeur, s.note(),
                utilisateurId, Instant.now(horloge), numerotation.recu());

        Map<UUID, Facture> parId = new LinkedHashMap<>();
        ordre.forEach(f -> parId.put(f.getId(), f));
        Imputation.Resultat r = Imputation.repartir(s.montant(),
                ordre.stream().map(f -> new Imputation.FactureOuverte(f.getId(), f.resteAPayer())).toList());
        boolean partiel = false;
        for (Imputation.Affectation a : r.affectations()) {
            Facture f = parId.get(a.factureId());
            f.imputer(a.montant(), aujourdhui, EmissionService.JOURS_AVANT_RETARD);
            p.affecter(f, a.montant());
            partiel |= !a.soldee();
        }

        // Paiement d'avance : factures des périodes suivantes, émises maintenant
        long excedent = r.excedent();
        int anticipees = 0;
        while (excedent > 0) {
            if (++anticipees > proprietes.facturesAvanceMax()) {
                throw new RegleMetierException("Le paiement couvre plus de " + proprietes.facturesAvanceMax()
                        + " périodes d'avance : vérifiez le montant");
            }
            Facture f = emission.emettreAnticipee(logement, location, payeur, aujourdhui);
            long part = Math.min(excedent, f.resteAPayer());
            f.imputer(part, aujourdhui, EmissionService.JOURS_AVANT_RETARD);
            p.affecter(f, part);
            partiel |= part < f.getMontantDu();
            excedent -= part;
        }

        p = paiements.save(p);
        long reste = factures.ouvertesPourMiseAJour(logementId, OUVERTES).stream().mapToLong(Facture::resteAPayer).sum();
        journal.tracer(utilisateurId, "ENREGISTREMENT_PAIEMENT", "paiement:" + p.getId(),
                s.montant() + " " + logement.devise() + ", reçu " + p.getNumeroRecu());
        // Publié pour tout moyen de paiement ; l'occupant sans compte est prévenu par SMS via son téléphone
        String telephonePayeur = location != null && location.locataireId() == null ? location.telephoneOccupant() : null;
        evenements.publier(new PaiementEnregistre(p.getId(), logementId, p.getLocataireId(), p.getMontant(),
                reste, partiel, p.getNumeroRecu(), p.getMoyen().name(), utilisateurId, payeur, telephonePayeur));
        return p;
    }

    /** Annulation tracée : les montants sont retirés des factures ; les factures d'avance devenues vides sont annulées. */
    @Transactional
    public Paiement annuler(UUID paiementId, UUID utilisateurId, String motif) {
        Paiement p = paiements.findById(paiementId)
                .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable"));
        logements.verifierGestion(p.getLogementId(), utilisateurId);
        Instant maintenant = Instant.now(horloge);
        LocalDate aujourdhui = LocalDate.now(horloge);
        p.annuler(motif, utilisateurId, maintenant);
        factures.ouvertesPourMiseAJour(p.getLogementId(), OUVERTES); // prend le verrou du logement
        for (AffectationPaiement a : p.getAffectations()) {
            Facture f = factures.findById(a.getFactureId()).orElseThrow();
            f.retirer(a.getMontant(), aujourdhui, EmissionService.JOURS_AVANT_RETARD);
            if (f.isAnticipee() && f.getMontantPaye() == 0 && f.getDateEmission().isEqual(p.getEnregistreLe()
                    .atZone(horloge.getZone()).toLocalDate())) {
                f.annuler("Annulation du paiement " + p.getNumeroRecu(), utilisateurId, maintenant);
            }
        }
        journal.tracer(utilisateurId, "ANNULATION_PAIEMENT", "paiement:" + p.getId(), motif);
        evenements.publier(new PaiementAnnule(p.getId(), p.getLogementId(), p.getLocataireId(), p.getMontant(), motif));
        return p;
    }

    @Transactional(readOnly = true)
    public List<Paiement> duLogement(UUID logementId, UUID utilisateurId) {
        logements.verifierGestion(logementId, utilisateurId);
        return paiements.findByLogementIdOrderByEnregistreLeDesc(logementId);
    }

    /** Historique du locataire : uniquement les paiements de ses propres locations (RG-9). */
    @Transactional(readOnly = true)
    public List<Paiement> duLocataire(UUID utilisateurId) {
        Set<UUID> mesLocations = logements.locationsDuLocataire(utilisateurId);
        return mesLocations.isEmpty() ? List.of() : paiements.findByLocationIdInOrderByEnregistreLeDesc(mesLocations);
    }

    @Transactional(readOnly = true)
    public Paiement consulter(UUID paiementId, UUID utilisateurId) {
        Paiement p = paiements.findById(paiementId)
                .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable"));
        boolean locataire = p.getLocationId() != null
                && logements.locationsDuLocataire(utilisateurId).contains(p.getLocationId());
        if (!locataire) {
            logements.verifierGestion(p.getLogementId(), utilisateurId);
        }
        return p;
    }

    /** Factures choisies d'abord (dans l'ordre donné), puis les autres ouvertes, la plus ancienne d'abord. */
    private static List<Facture> ordonner(List<Facture> ouvertes, List<UUID> choisies) {
        if (choisies == null || choisies.isEmpty()) {
            return ouvertes;
        }
        List<Facture> ordre = new ArrayList<>();
        for (UUID id : choisies) {
            Facture f = ouvertes.stream().filter(x -> x.getId().equals(id)).findFirst()
                    .orElseThrow(() -> new RegleMetierException("Facture " + id + " introuvable ou déjà soldée"));
            if (!ordre.contains(f)) {
                ordre.add(f);
            }
        }
        ouvertes.stream().filter(f -> !ordre.contains(f)).forEach(ordre::add);
        return ordre;
    }
}
