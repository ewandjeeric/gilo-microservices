package com.gilo.logements.web;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.gilo.commun.securite.Identite;
import com.gilo.logements.entite.Devise;
import com.gilo.logements.entite.Periodicite;
import com.gilo.logements.entite.Location;
import com.gilo.logements.service.LocationService;
import com.gilo.logements.entite.Logement;
import com.gilo.logements.service.LogementService;
import com.gilo.logements.entite.PhotoLogement;

@RestController
@RequestMapping("/api/v1/logements")
class LogementController {

    record SaisieLogement(@Size(max = 120) String nom, @Size(max = 80) String ville, @Size(max = 80) String quartier,
                          Logement.Type type, @Positive Long loyer, Periodicite periodicite,
                          @Min(1) @Max(31) Integer jourEcheance, Boolean estPublic, Devise devise) {
        LogementService.Saisie versSaisie() {
            return new LogementService.Saisie(nom, ville, quartier, type, loyer, periodicite, jourEcheance, estPublic,
                    devise);
        }
    }

    record PhotoVue(UUID id, int ordre, boolean couverture) {
        static PhotoVue de(PhotoLogement p) {
            return new PhotoVue(p.getId(), p.getOrdre(), p.isCouverture());
        }
    }

    record LocationVue(UUID id, UUID locataireId, String nomOccupant, String telephoneOccupant, LocalDate debut,
                       LocalDate fin, Location.Statut statut) {
        static LocationVue de(Location l) {
            return new LocationVue(l.getId(), l.getLocataireId(), l.getNomOccupant(), l.getTelephoneOccupant(),
                    l.getDebut(), l.getFin(), l.getStatut());
        }
    }

    record LogementVue(UUID id, String nom, String ville, String quartier, Logement.Type type, long loyer, Devise devise,
                       Periodicite periodicite, int jourEcheance, Logement.Occupation occupation, boolean estPublic,
                       boolean actif, String role, String jetonPartage, List<PhotoVue> photos, LocationVue locationActive) {
    }

    /**
     * Vue d'un logement ouvert par lien de partage. complet = false (personne non connectée) : seuls loyer et
     * periodicite sont renseignés.
     */
    record LogementPartageVue(UUID id, String nom, String ville, String quartier, Logement.Type type, long loyer,
                              Devise devise, Periodicite periodicite, Boolean libre, List<PhotoVue> photos, boolean complet) {
    }

    record AssociationLocataire(String contactLocataire, @Size(max = 120) String nomOccupant,
                                String telephoneOccupant, LocalDate debut) {
    }

    private final LogementService logements;
    private final LocationService locations;

    LogementController(LogementService logements, LocationService locations) {
        this.logements = logements;
        this.locations = locations;
    }

    @GetMapping
    List<LogementVue> mesLogements() {
        UUID moi = Identite.idCourant();
        return logements.mesLogements(moi).entrySet().stream().map(e -> vue(e.getKey(), e.getValue())).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    LogementVue creer(@Valid @RequestBody SaisieLogement s) {
        return vue(logements.creer(Identite.idCourant(), s.versSaisie()), "BAILLEUR");
    }

    @GetMapping("/{id}")
    LogementVue detail(@PathVariable UUID id) {
        UUID moi = Identite.idCourant();
        Logement l = logements.detail(id, moi);
        return vue(l, l.getBailleurId().equals(moi) ? "BAILLEUR" : "COLLABORATEUR");
    }

    @PatchMapping("/{id}")
    LogementVue modifier(@PathVariable UUID id, @Valid @RequestBody SaisieLogement s) {
        UUID moi = Identite.idCourant();
        Logement l = logements.modifier(id, moi, s.versSaisie());
        return vue(l, l.getBailleurId().equals(moi) ? "BAILLEUR" : "COLLABORATEUR");
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void supprimer(@PathVariable UUID id) {
        logements.supprimer(id, Identite.idCourant());
    }

    @PostMapping("/{id}/desactivation")
    LogementVue desactiver(@PathVariable UUID id) {
        return vue(logements.desactiver(id, Identite.idCourant()), "BAILLEUR");
    }

    @PostMapping("/{id}/reactivation")
    LogementVue reactiver(@PathVariable UUID id) {
        return vue(logements.reactiver(id, Identite.idCourant()), "BAILLEUR");
    }

    /**
     * Fiche d'un logement ouvert par lien de partage (route publique). Sans compte, seuls le loyer et sa périodicité
     * sont visibles ; connecté, la personne voit tout le logement et ses photos.
     */
    @GetMapping("/partage/{jeton}")
    LogementPartageVue parPartage(@PathVariable String jeton) {
        Logement l = logements.parJetonDePartage(jeton);
        if (!Identite.estConnecte()) {
            return new LogementPartageVue(null, null, null, null, null, l.getLoyer(), l.getDevise(), l.getPeriodicite(),
                    null, List.of(), false);
        }
        return new LogementPartageVue(l.getId(), l.getNom(), l.getVille(), l.getQuartier(), l.getType(), l.getLoyer(),
                l.getDevise(), l.getPeriodicite(), l.getOccupation() == Logement.Occupation.LIBRE,
                logements.photos(l.getId()).stream().map(PhotoVue::de).toList(), true);
    }

    // ---------- Photos ----------

    @PostMapping(path = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    PhotoVue ajouterPhoto(@PathVariable UUID id, @RequestParam("fichier") MultipartFile fichier) {
        return PhotoVue.de(logements.ajouterPhoto(id, Identite.idCourant(), fichier));
    }

    @GetMapping("/{id}/photos/{photoId}")
    ResponseEntity<Resource> lirePhoto(@PathVariable UUID id, @PathVariable UUID photoId,
                                       @RequestParam(name = "jeton", required = false) String jeton) {
        return image(logements.lirePhoto(id, photoId, Identite.idCourant(), jeton));
    }

    private static ResponseEntity<Resource> image(Resource r) {
        String nom = r.getFilename() == null ? "" : r.getFilename();
        return ResponseEntity.ok().contentType(nom.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG).body(r);
    }

    @PostMapping("/{id}/photos/{photoId}/couverture")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void couverture(@PathVariable UUID id, @PathVariable UUID photoId) {
        logements.definirCouverture(id, photoId, Identite.idCourant());
    }

    @DeleteMapping("/{id}/photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void supprimerPhoto(@PathVariable UUID id, @PathVariable UUID photoId) {
        logements.supprimerPhoto(id, photoId, Identite.idCourant());
    }

    // ---------- Locations ----------

    @PostMapping("/{id}/locations")
    @ResponseStatus(HttpStatus.CREATED)
    LocationVue associer(@PathVariable UUID id, @Valid @RequestBody AssociationLocataire a) {
        return LocationVue.de(locations.associer(id, Identite.idCourant(), a.contactLocataire(), a.nomOccupant(),
                a.telephoneOccupant(), a.debut()));
    }

    @GetMapping("/{id}/locations")
    List<LocationVue> historique(@PathVariable UUID id) {
        return locations.historique(id, Identite.idCourant()).stream().map(LocationVue::de).toList();
    }

    private LogementVue vue(Logement l, String role) {
        LocationVue active = locations.active(l.getId()).map(LocationVue::de).orElse(null);
        return new LogementVue(l.getId(), l.getNom(), l.getVille(), l.getQuartier(), l.getType(), l.getLoyer(),
                l.getDevise(), l.getPeriodicite(), l.getJourEcheance(), l.getOccupation(), l.isEstPublic(), l.isActif(), role,
                "BAILLEUR".equals(role) ? l.getJetonPartage() : null,
                logements.photos(l.getId()).stream().map(PhotoVue::de).toList(), active);
    }
}
