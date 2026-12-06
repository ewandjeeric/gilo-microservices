package com.gilo.logements.web;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.gilo.commun.securite.Identite;
import com.gilo.logements.entite.Logement;
import com.gilo.logements.repository.LogementRepository;
import com.gilo.logements.entite.Location;
import com.gilo.logements.service.LocationService;

@RestController
class LocationController {

    record FinLocation(LocalDate date) {
    }

    record MaLocationVue(UUID locationId, UUID logementId, String logement, String ville, String quartier,
                         long loyer, LocalDate debut, LocalDate fin, Location.Statut statut) {
    }

    private final LocationService locations;
    private final LogementRepository logements;

    LocationController(LocationService locations, LogementRepository logements) {
        this.locations = locations;
        this.logements = logements;
    }

    /** Départ du locataire : par le locataire lui-même ou par un gestionnaire du logement. */
    @PostMapping("/api/v1/locations/{id}/fin")
    MaLocationVue terminer(@PathVariable UUID id, @RequestBody(required = false) FinLocation f) {
        return vue(locations.terminer(id, Identite.idCourant(), f == null ? null : f.date()));
    }

    /** Espace locataire : ses locations passées et en cours. */
    @GetMapping("/api/v1/moi/locations")
    List<MaLocationVue> mesLocations() {
        return locations.mesLocations(Identite.idCourant()).stream().map(this::vue).toList();
    }

    private MaLocationVue vue(Location l) {
        Logement lg = logements.findById(l.getLogementId()).orElseThrow();
        return new MaLocationVue(l.getId(), lg.getId(), lg.getNom(), lg.getVille(), lg.getQuartier(), lg.getLoyer(),
                l.getDebut(), l.getFin(), l.getStatut());
    }
}
