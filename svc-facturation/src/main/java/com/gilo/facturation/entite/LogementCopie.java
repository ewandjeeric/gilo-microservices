package com.gilo.facturation.entite;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.gilo.commun.evenements.contrats.LogementInfos;
import com.gilo.facturation.service.LogementResume;

/** Copie locale d'un logement : loyer, périodicité et jour d'échéance servent à émettre les factures. */
@Entity
@Table(name = "logement_copie")
public class LogementCopie {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID bailleurId;

    private String nom;
    private String ville;
    private String quartier;

    @Column(nullable = false)
    private long loyer;

    /** Devise du loyer (code ISO 4217). */
    @Column(nullable = false, length = 3)
    private String devise = "XAF";

    @Column(nullable = false)
    private String periodicite;

    @Column(nullable = false)
    private int moisParPeriode;

    @Column(nullable = false)
    private int jourEcheance;

    @Column(nullable = false)
    private boolean actif;

    @Column(nullable = false)
    private boolean occupe;

    protected LogementCopie() {
    }

    public LogementCopie(UUID id) {
        this.id = id;
    }

    public void appliquer(LogementInfos i) {
        this.bailleurId = i.bailleurId();
        this.nom = i.nom();
        this.ville = i.ville();
        this.quartier = i.quartier();
        this.loyer = i.loyer();
        if (i.devise() != null) this.devise = i.devise(); // absente des événements publiés avant son ajout
        this.periodicite = i.periodicite();
        this.moisParPeriode = i.moisParPeriode();
        this.jourEcheance = i.jourEcheance();
        this.actif = i.actif();
        this.occupe = i.occupe();
    }

    public LogementResume resume() {
        return new LogementResume(id, bailleurId, nom, ville, quartier, loyer, periodicite, moisParPeriode,
                jourEcheance, occupe, actif, devise);
    }

    public UUID getId() { return id; }
    public UUID getBailleurId() { return bailleurId; }
}
