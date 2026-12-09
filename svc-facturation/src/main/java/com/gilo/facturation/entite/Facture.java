package com.gilo.facturation.entite;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.gilo.commun.erreur.ConflitException;
import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.facturation.domaine.Cadence;
import com.gilo.facturation.entite.StatutFacture;

/**
 * Facture de loyer d'une période, émise avant sa date d'échéance. Elle suit ce qui a été payé
 * et le reste à payer ; une fois soldée, elle donne lieu à une quittance.
 */
@Entity
@Table(name = "facture")
public class Facture {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    private long version;

    @Column(nullable = false, unique = true)
    private String numero;

    @Column(nullable = false)
    private UUID logementId;

    private UUID locationId;
    private UUID locataireId;

    /** Nom de la personne à qui la facture est adressée (locataire ou occupant non inscrit). */
    @Column(nullable = false)
    private String destinataire;

    /** Premier jour de la période facturée. */
    @Column(nullable = false)
    private LocalDate periodeDebut;

    @Column(nullable = false)
    private int moisParPeriode;

    /** Durée de la période en jours (hebdomadaire : 7, journalière : 1) ; 0 pour une période en mois. */
    @Column(nullable = false)
    private int joursParPeriode;

    @Column(nullable = false)
    private String periodeLibelle;

    @Column(nullable = false)
    private LocalDate dateEmission;

    @Column(nullable = false)
    private LocalDate dateEcheance;

    @Column(nullable = false)
    private long montantDu;

    @Column(nullable = false)
    private long montantPaye;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutFacture statut = StatutFacture.EMISE;

    /** Émise avant sa date normale, à la suite d'un paiement d'avance. */
    @Column(nullable = false)
    private boolean anticipee;

    private LocalDate soldeeLe;
    private String motifAnnulation;
    private UUID annuleePar;
    private Instant annuleeLe;

    protected Facture() {
    }

    public Facture(String numero, UUID logementId, UUID locationId, UUID locataireId, String destinataire,
            LocalDate periodeDebut, Cadence cadence, String periodeLibelle, LocalDate dateEmission,
            LocalDate dateEcheance, long montantDu, boolean anticipee) {
        if (montantDu <= 0) {
            throw new RegleMetierException("Le montant d'une facture doit être positif");
        }
        this.numero = numero;
        this.logementId = logementId;
        this.locationId = locationId;
        this.locataireId = locataireId;
        this.destinataire = destinataire;
        this.periodeDebut = periodeDebut;
        this.moisParPeriode = cadence.mois();
        this.joursParPeriode = cadence.jours();
        this.periodeLibelle = periodeLibelle;
        this.dateEmission = dateEmission;
        this.dateEcheance = dateEcheance;
        this.montantDu = montantDu;
        this.anticipee = anticipee;
    }

    public long resteAPayer() {
        return statut == StatutFacture.ANNULEE ? 0 : Math.max(0, montantDu - montantPaye);
    }

    /** Ajoute une part de paiement ; ne peut jamais dépasser le reste à payer. */
    public void imputer(long montant, LocalDate aujourdhui, int joursAvantRetard) {
        if (!statut.ouverte()) {
            throw new ConflitException("La facture " + numero + " n'accepte plus de paiement");
        }
        if (montant <= 0 || montant > resteAPayer()) {
            throw new RegleMetierException("Montant imputé invalide pour la facture " + numero);
        }
        montantPaye += montant;
        if (montantPaye >= montantDu) {
            soldeeLe = aujourdhui;
        }
        recalculer(aujourdhui, joursAvantRetard);
    }

    /** Retire une part de paiement, à la suite de l'annulation tracée de ce paiement. */
    public void retirer(long montant, LocalDate aujourdhui, int joursAvantRetard) {
        montantPaye = Math.max(0, montantPaye - montant);
        soldeeLe = null;
        recalculer(aujourdhui, joursAvantRetard);
    }

    public void recalculer(LocalDate aujourdhui, int joursAvantRetard) {
        statut = StatutFacture.calculer(montantDu, montantPaye, dateEcheance, joursAvantRetard, aujourdhui,
                statut == StatutFacture.ANNULEE);
    }

    /** Annulation motivée, possible uniquement si aucun paiement n'est imputé (RG-10). */
    public void annuler(String motif, UUID par, Instant le) {
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif d'annulation est obligatoire");
        }
        if (montantPaye > 0) {
            throw new ConflitException("Annulez d'abord les paiements imputés sur cette facture");
        }
        if (statut == StatutFacture.ANNULEE) {
            throw new ConflitException("Facture déjà annulée");
        }
        this.statut = StatutFacture.ANNULEE;
        this.motifAnnulation = motif;
        this.annuleePar = par;
        this.annuleeLe = le;
    }

    public UUID getId() { return id; }
    public String getNumero() { return numero; }
    public UUID getLogementId() { return logementId; }
    public UUID getLocationId() { return locationId; }
    public UUID getLocataireId() { return locataireId; }
    public String getDestinataire() { return destinataire; }
    public LocalDate getPeriodeDebut() { return periodeDebut; }
    public int getMoisParPeriode() { return moisParPeriode; }
    public int getJoursParPeriode() { return joursParPeriode; }
    public Cadence cadence() { return Cadence.enregistree(moisParPeriode, joursParPeriode); }
    public String getPeriodeLibelle() { return periodeLibelle; }
    public LocalDate getDateEmission() { return dateEmission; }
    public LocalDate getDateEcheance() { return dateEcheance; }
    public long getMontantDu() { return montantDu; }
    public long getMontantPaye() { return montantPaye; }
    public StatutFacture getStatut() { return statut; }
    public boolean isAnticipee() { return anticipee; }
    public LocalDate getSoldeeLe() { return soldeeLe; }
    public String getMotifAnnulation() { return motifAnnulation; }
    public UUID getAnnuleePar() { return annuleePar; }
    public Instant getAnnuleeLe() { return annuleeLe; }
}
