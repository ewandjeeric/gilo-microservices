package com.gilo.facturation.entite;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Part d'un paiement imputée sur une facture. */
@Entity
@Table(name = "affectation_paiement")
public class AffectationPaiement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paiement_id")
    private Paiement paiement;

    @Column(nullable = false)
    private UUID factureId;

    /** Copie du numéro et de la période, pour le reçu. */
    @Column(nullable = false)
    private String numeroFacture;

    @Column(nullable = false)
    private String periodeLibelle;

    @Column(nullable = false)
    private long montant;

    @Column(nullable = false)
    private int rang;

    protected AffectationPaiement() {
    }

    public AffectationPaiement(Paiement paiement, UUID factureId, String numeroFacture, String periodeLibelle, long montant,
                        int rang) {
        this.paiement = paiement;
        this.factureId = factureId;
        this.numeroFacture = numeroFacture;
        this.periodeLibelle = periodeLibelle;
        this.montant = montant;
        this.rang = rang;
    }

    public UUID getId() { return id; }
    public UUID getFactureId() { return factureId; }
    public String getNumeroFacture() { return numeroFacture; }
    public String getPeriodeLibelle() { return periodeLibelle; }
    public long getMontant() { return montant; }
    public int getRang() { return rang; }
}
