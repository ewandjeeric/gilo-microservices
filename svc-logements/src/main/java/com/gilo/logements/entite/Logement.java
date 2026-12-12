package com.gilo.logements.entite;

import java.time.Instant;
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

import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.commun.evenements.contrats.LogementInfos;


@Entity
@Table(name = "logement")
public class Logement {

    public enum Type { STUDIO, APPARTEMENT, MAISON, CHAMBRE, VILLA }

    public enum Occupation { LIBRE, OCCUPE }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Version
    private long version;

    @Column(nullable = false)
    private UUID bailleurId;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String ville;

    @Column(nullable = false)
    private String quartier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    /** Montant du loyer par période, dans la devise du logement. */
    @Column(nullable = false)
    private long loyer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Devise devise = Devise.XAF;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Periodicite periodicite;

    /** Jour du mois où le loyer est dû (1 à 31, ramené au dernier jour pour les mois courts). */
    @Column(nullable = false)
    private int jourEcheance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Occupation occupation = Occupation.LIBRE;

    /** Visible de tous dans la recherche (phase 2), seulement s'il est libre. */
    @Column(nullable = false)
    private boolean estPublic;

    @Column(nullable = false)
    private boolean actif = true;

    @Column(nullable = false, unique = true)
    private String jetonPartage;

    @Column(nullable = false)
    private Instant creeLe;

    protected Logement() {
    }

    public Logement(UUID bailleurId, String nom, String ville, String quartier, Type type, long loyer,
                    Periodicite periodicite, int jourEcheance, Devise devise, String jetonPartage, Instant creeLe) {
        this.bailleurId = bailleurId;
        this.jetonPartage = jetonPartage;
        this.creeLe = creeLe;
        modifier(nom, ville, quartier, type, loyer, periodicite, jourEcheance, devise);
    }

    public void modifier(String nom, String ville, String quartier, Type type, Long loyer,
                         Periodicite periodicite, Integer jourEcheance, Devise devise) {
        if (devise != null) this.devise = devise;
        if (nom != null) this.nom = nom;
        if (ville != null) this.ville = ville;
        if (quartier != null) this.quartier = quartier;
        if (type != null) this.type = type;
        if (loyer != null) {
            if (loyer <= 0) throw new RegleMetierException("Le loyer doit être positif");
            this.loyer = loyer;
        }
        if (periodicite != null) this.periodicite = periodicite;
        if (jourEcheance != null) {
            if (jourEcheance < 1 || jourEcheance > 31) throw new RegleMetierException("Jour d'échéance entre 1 et 31");
            this.jourEcheance = jourEcheance;
        }
    }

    public void rendrePublic(boolean publicDemande) {
        this.estPublic = publicDemande;
    }

    public void occuper() { this.occupation = Occupation.OCCUPE; }
    public void liberer() { this.occupation = Occupation.LIBRE; }
    public void desactiver() { this.actif = false; }
    public void reactiver() { this.actif = true; }

    /** Visible dans la recherche publique : statut public activé et logement libre. */
    public boolean visibleDansLaRecherche() {
        return actif && estPublic && occupation == Occupation.LIBRE;
    }

    /** État transmis aux autres services (événements LogementCree et LogementModifie). */
    public LogementInfos infos() {
        return new LogementInfos(id, bailleurId, nom, ville, quartier, loyer, periodicite.name(), periodicite.mois(),
                jourEcheance, actif, occupation == Occupation.OCCUPE, devise.name());
    }

    public UUID getId() { return id; }
    public UUID getBailleurId() { return bailleurId; }
    public String getNom() { return nom; }
    public String getVille() { return ville; }
    public String getQuartier() { return quartier; }
    public Type getType() { return type; }
    public long getLoyer() { return loyer; }
    public Devise getDevise() { return devise; }
    public Periodicite getPeriodicite() { return periodicite; }
    public int getJourEcheance() { return jourEcheance; }
    public Occupation getOccupation() { return occupation; }
    public boolean isEstPublic() { return estPublic; }
    public boolean isActif() { return actif; }
    public String getJetonPartage() { return jetonPartage; }
    public Instant getCreeLe() { return creeLe; }
}
