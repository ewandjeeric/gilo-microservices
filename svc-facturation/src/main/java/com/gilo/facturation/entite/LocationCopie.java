package com.gilo.facturation.entite;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.gilo.facturation.service.LocationResume;

/** Copie locale d'une location (LocationDemarree, LocationTerminee). */
@Entity
@Table(name = "location_copie")
public class LocationCopie {

    @Id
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

    protected LocationCopie() {
    }

    public LocationCopie(UUID id, UUID logementId, UUID locataireId, String nomOccupant, String telephoneOccupant,
                         LocalDate debut) {
        this.id = id;
        this.logementId = logementId;
        this.locataireId = locataireId;
        this.nomOccupant = nomOccupant;
        this.telephoneOccupant = telephoneOccupant;
        this.debut = debut;
    }

    public void terminer(LocalDate fin) {
        this.fin = fin;
    }

    public LocationResume resume() {
        return new LocationResume(id, logementId, locataireId, nomOccupant, telephoneOccupant, debut, fin, fin == null);
    }

    public UUID getId() { return id; }
    public UUID getLogementId() { return logementId; }
    public UUID getLocataireId() { return locataireId; }
    public LocalDate getFin() { return fin; }
}
