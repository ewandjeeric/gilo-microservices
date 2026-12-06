package com.gilo.logements.entite;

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

import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.commun.evenements.contrats.LocationDemarree;

/**
 * Occupation d'un logement dans le temps. Le locataire peut être un utilisateur GILO
 * (locataireId) ou un occupant non inscrit, désigné par son nom.
 */
@Entity
@Table(name = "location")
public class Location {

    public enum Statut { ACTIVE, TERMINEE }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID logementId;

    private UUID locataireId;

    @Column(nullable = false)
    private String nomOccupant;

    private String telephoneOccupant;

    @Column(nullable = false)
    private LocalDate debut;

    private LocalDate fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut = Statut.ACTIVE;

    protected Location() {
    }

    public Location(UUID logementId, UUID locataireId, String nomOccupant, String telephoneOccupant, LocalDate debut) {
        this.logementId = logementId;
        this.locataireId = locataireId;
        this.nomOccupant = nomOccupant;
        this.telephoneOccupant = telephoneOccupant;
        this.debut = debut;
    }

    public void terminer(LocalDate date) {
        if (statut == Statut.TERMINEE) {
            throw new RegleMetierException("Cette location est déjà terminée");
        }
        if (date.isBefore(debut)) {
            throw new RegleMetierException("La date de fin précède le début de la location");
        }
        this.fin = date;
        this.statut = Statut.TERMINEE;
    }

    public LocationDemarree demarrage() {
        return new LocationDemarree(id, logementId, locataireId, nomOccupant, telephoneOccupant, debut);
    }

    public UUID getId() { return id; }
    public UUID getLogementId() { return logementId; }
    public UUID getLocataireId() { return locataireId; }
    public String getNomOccupant() { return nomOccupant; }
    public String getTelephoneOccupant() { return telephoneOccupant; }
    public LocalDate getDebut() { return debut; }
    public LocalDate getFin() { return fin; }
    public Statut getStatut() { return statut; }
}
