package com.gilo.facturation.entite;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import com.gilo.commun.erreur.ConflitException;
import com.gilo.commun.erreur.RegleMetierException;

/** Règlement total ou partiel d'une ou plusieurs factures. Jamais supprimé, seulement annulé. */
@Entity
@Table(name = "paiement")
public class Paiement {

    public enum Moyen { ESPECES, MOBILE_MONEY, VIREMENT }

    /** EN_ATTENTE et ECHOUE serviront au paiement mobile intégré (phase 2). */
    public enum Statut { EN_ATTENTE, CONFIRME, ECHOUE, ANNULE }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID logementId;

    private UUID locationId;
    private UUID locataireId;

    @Column(nullable = false)
    private long montant;

    @Column(nullable = false)
    private LocalDate datePaiement;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Moyen moyen;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut = Statut.CONFIRME;

    /** Nom de la personne qui paie, saisi lorsqu'aucun locataire inscrit n'est associé. */
    private String nomPayeur;

    private String note;

    @Column(nullable = false)
    private UUID enregistrePar;

    @Column(nullable = false)
    private Instant enregistreLe;

    @Column(nullable = false, unique = true)
    private String numeroRecu;

    private String motifAnnulation;
    private UUID annulePar;
    private Instant annuleLe;

    @OneToMany(mappedBy = "paiement", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("rang")
    private List<AffectationPaiement> affectations = new ArrayList<>();

    protected Paiement() {
    }

    public Paiement(UUID logementId, UUID locationId, UUID locataireId, long montant, LocalDate datePaiement, Moyen moyen,
             String nomPayeur, String note, UUID enregistrePar, Instant enregistreLe, String numeroRecu) {
        if (montant <= 0) {
            throw new RegleMetierException("Le montant du paiement doit être positif");
        }
        this.logementId = logementId;
        this.locationId = locationId;
        this.locataireId = locataireId;
        this.montant = montant;
        this.datePaiement = datePaiement;
        this.moyen = moyen;
        this.nomPayeur = nomPayeur;
        this.note = note;
        this.enregistrePar = enregistrePar;
        this.enregistreLe = enregistreLe;
        this.numeroRecu = numeroRecu;
    }

    public void affecter(Facture facture, long part) {
        affectations.add(new AffectationPaiement(this, facture.getId(), facture.getNumero(),
                facture.getPeriodeLibelle(), part, affectations.size()));
    }

    public void annuler(String motif, UUID par, Instant le) {
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif d'annulation est obligatoire");
        }
        if (statut != Statut.CONFIRME) {
            throw new ConflitException("Seul un paiement confirmé peut être annulé");
        }
        this.statut = Statut.ANNULE;
        this.motifAnnulation = motif;
        this.annulePar = par;
        this.annuleLe = le;
    }

    public UUID getId() { return id; }
    public UUID getLogementId() { return logementId; }
    public UUID getLocationId() { return locationId; }
    public UUID getLocataireId() { return locataireId; }
    public long getMontant() { return montant; }
    public LocalDate getDatePaiement() { return datePaiement; }
    public Moyen getMoyen() { return moyen; }
    public Statut getStatut() { return statut; }
    public String getNomPayeur() { return nomPayeur; }
    public String getNote() { return note; }
    public UUID getEnregistrePar() { return enregistrePar; }
    public Instant getEnregistreLe() { return enregistreLe; }
    public String getNumeroRecu() { return numeroRecu; }
    public String getMotifAnnulation() { return motifAnnulation; }
    public UUID getAnnulePar() { return annulePar; }
    public Instant getAnnuleLe() { return annuleLe; }
    public List<AffectationPaiement> getAffectations() { return affectations; }
}
