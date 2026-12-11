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
import com.gilo.logements.entite.Devise;
import com.gilo.logements.entite.Periodicite;
import com.gilo.logements.service.LocationService;
import com.gilo.logements.service.LogementService;

@RestController
class LocationController {

    record FinLocation(LocalDate date) {
    }

    /**
     * Location vue par le locataire. Les photos ne sont fournies que pour la location en cours (seul le locataire
     * actuel peut les lire).
     */
    record MaLocationVue(UUID locationId, UUID logementId, String logement, String ville, String quartier,
                         long loyer, Devise devise, LocalDate debut, LocalDate fin, Location.Statut statut, Logement.Type type,
                         Periodicite periodicite, int jourEcheance, List<LogementController.PhotoVue> photos) {
    }

    private final LocationService locations;
    private final LogementRepository logements;
    private final LogementService service;

    LocationController(LocationService locations, LogementRepository logements, LogementService service) {
        this.locations = locations;
        this.logements = logements;
        this.service = service;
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
        List<LogementController.PhotoVue> photos = l.getStatut() == Location.Statut.ACTIVE
                ? service.photos(lg.getId()).stream().map(LogementController.PhotoVue::de).toList()
                : List.of();
        return new MaLocationVue(l.getId(), lg.getId(), lg.getNom(), lg.getVille(), lg.getQuartier(), lg.getLoyer(),
                lg.getDevise(), l.getDebut(), l.getFin(), l.getStatut(), lg.getType(), lg.getPeriodicite(), lg.getJourEcheance(), photos);
    }
}
