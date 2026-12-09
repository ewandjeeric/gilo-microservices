package com.gilo.logements.service;

import com.gilo.logements.entite.Location;
import com.gilo.logements.entite.Logement;
import com.gilo.logements.entite.PhotoLogement;
import com.gilo.logements.repository.CollaborateurLogementRepository;
import com.gilo.logements.repository.LogementFactureRepository;
import com.gilo.logements.repository.LocationRepository;
import com.gilo.logements.repository.LogementRepository;
import com.gilo.logements.repository.PhotoLogementRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.gilo.commun.erreur.ConflitException;
import com.gilo.commun.erreur.RegleMetierException;
import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.journal.Journal;
import com.gilo.commun.stockage.Images;
import com.gilo.commun.stockage.StockageFichiers;
import com.gilo.commun.evenements.PublicateurEvenements;
import com.gilo.commun.evenements.contrats.LogementSupprime;
import com.gilo.logements.entite.Periodicite;

/** Enregistrement, modification, photos et retrait des logements (UC-02). */
@Service
public class LogementService {

    public static final int PHOTOS_MAX = 8;

    public record Saisie(String nom, String ville, String quartier, Logement.Type type, Long loyer,
                         Periodicite periodicite, Integer jourEcheance, Boolean estPublic) {
    }

    private static final SecureRandom ALEATOIRE = new SecureRandom();

    private final LogementRepository logements;
    private final PhotoLogementRepository photos;
    private final LocationRepository locations;
    private final CollaborateurLogementRepository collaborations;
    private final ControleAcces acces;
    private final LogementFactureRepository factures;
    private final PublicateurEvenements evenements;
    private final StockageFichiers stockage;
    private final Journal journal;
    private final Clock horloge;

    LogementService(LogementRepository logements, PhotoLogementRepository photos, LocationRepository locations,
                    CollaborateurLogementRepository collaborations, ControleAcces acces,
                    LogementFactureRepository factures, PublicateurEvenements evenements, StockageFichiers stockage,
                    Journal journal, Clock horloge) {
        this.logements = logements;
        this.photos = photos;
        this.locations = locations;
        this.collaborations = collaborations;
        this.acces = acces;
        this.factures = factures;
        this.evenements = evenements;
        this.stockage = stockage;
        this.journal = journal;
        this.horloge = horloge;
    }

    @Transactional
    public Logement creer(UUID bailleurId, Saisie s) {
        if (s.nom() == null || s.ville() == null || s.quartier() == null || s.type() == null || s.loyer() == null
                || s.periodicite() == null || s.jourEcheance() == null) {
            throw new RegleMetierException("Nom, ville, quartier, type, loyer, périodicité et jour d'échéance sont obligatoires");
        }
        Logement l = new Logement(bailleurId, s.nom(), s.ville(), s.quartier(), s.type(), s.loyer(), s.periodicite(),
                s.jourEcheance(), nouveauJeton(), Instant.now(horloge));
        // Privé par défaut (RG-3) : le statut public est un choix explicite du bailleur
        l.rendrePublic(Boolean.TRUE.equals(s.estPublic()));
        l = logements.save(l);
        evenements.publier("LogementCree", l.infos());
        return l;
    }

    @Transactional
    public Logement modifier(UUID logementId, UUID utilisateurId, Saisie s) {
        Logement l = acces.gestion(logementId, utilisateurId);
        l.modifier(s.nom(), s.ville(), s.quartier(), s.type(), s.loyer(), s.periodicite(), s.jourEcheance());
        if (s.estPublic() != null) {
            acces.bailleur(logementId, utilisateurId);
            l.rendrePublic(s.estPublic());
        }
        evenements.publier("LogementModifie", l.infos());
        return l;
    }

    /** Logements du bailleur et logements qui lui sont confiés comme collaborateur, avec son rôle. */
    @Transactional(readOnly = true)
    public Map<Logement, String> mesLogements(UUID utilisateurId) {
        Map<Logement, String> resultat = new LinkedHashMap<>();
        logements.findByBailleurIdOrderByCreeLeDesc(utilisateurId).forEach(l -> resultat.put(l, "BAILLEUR"));
        List<UUID> confies = new ArrayList<>();
        collaborations.findByCollaborateurId(utilisateurId).forEach(c -> confies.add(c.getLogementId()));
        if (!confies.isEmpty()) {
            logements.findByIdInOrderByCreeLeDesc(confies).forEach(l -> resultat.putIfAbsent(l, "COLLABORATEUR"));
        }
        return resultat;
    }

    @Transactional(readOnly = true)
    public Logement detail(UUID logementId, UUID utilisateurId) {
        return acces.gestion(logementId, utilisateurId);
    }

    @Transactional(readOnly = true)
    public Logement parJetonDePartage(String jeton) {
        return logements.findByJetonPartage(jeton).filter(Logement::isActif)
                .orElseThrow(() -> new RessourceIntrouvableException("Lien de partage invalide"));
    }

    /** Suppression définitive, impossible si le logement a déjà une facture ou un paiement (RG-2). */
    @Transactional
    public void supprimer(UUID logementId, UUID utilisateurId) {
        Logement l = acces.bailleur(logementId, utilisateurId);
        if (factures.existsById(logementId)) {
            throw new ConflitException("Ce logement a déjà des factures ou des paiements : il peut être désactivé, mais pas supprimé");
        }
        if (locations.findByLogementIdAndStatut(logementId, Location.Statut.ACTIVE).isPresent()) {
            throw new ConflitException("Terminez d'abord la location en cours");
        }
        photos.findByLogementIdOrderByOrdre(logementId).forEach(p -> {
            stockage.supprimer(p.getChemin());
            photos.delete(p);
        });
        // Sans paiement, l'historique d'occupation n'a pas de valeur comptable : il part avec le logement
        locations.deleteAll(locations.findByLogementIdOrderByDebutDesc(logementId));
        logements.delete(l);
        collaborations.supprimerLogement(logementId);
        evenements.publier(new LogementSupprime(logementId, l.getBailleurId()));
        journal.tracer(utilisateurId, "SUPPRESSION_LOGEMENT", "logement:" + logementId, l.getNom());
    }

    @Transactional
    public Logement desactiver(UUID logementId, UUID utilisateurId) {
        Logement l = acces.bailleur(logementId, utilisateurId);
        l.desactiver();
        evenements.publier("LogementModifie", l.infos());
        journal.tracer(utilisateurId, "DESACTIVATION_LOGEMENT", "logement:" + logementId, null);
        return l;
    }

    @Transactional
    public Logement reactiver(UUID logementId, UUID utilisateurId) {
        Logement l = acces.bailleur(logementId, utilisateurId);
        l.reactiver();
        evenements.publier("LogementModifie", l.infos());
        return l;
    }

    // ---------- Photos ----------

    @Transactional
    public PhotoLogement ajouterPhoto(UUID logementId, UUID utilisateurId, MultipartFile fichier) {
        acces.gestion(logementId, utilisateurId);
        long nombre = photos.countByLogementId(logementId);
        if (nombre >= PHOTOS_MAX) {
            throw new RegleMetierException("Un logement peut avoir au plus " + PHOTOS_MAX + " photos");
        }
        byte[] contenu;
        try {
            contenu = fichier.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String ext = Images.verifier(fichier, contenu);
        String chemin = stockage.enregistrer("logements/" + logementId, ext, contenu);
        return photos.save(new PhotoLogement(logementId, chemin, (int) nombre));
    }

    @Transactional(readOnly = true)
    public List<PhotoLogement> photos(UUID logementId) {
        return photos.findByLogementIdOrderByOrdre(logementId);
    }

    @Transactional
    public void supprimerPhoto(UUID logementId, UUID photoId, UUID utilisateurId) {
        acces.gestion(logementId, utilisateurId);
        PhotoLogement p = photo(logementId, photoId);
        stockage.supprimer(p.getChemin());
        photos.delete(p);
        photos.flush();
        renumeroter(logementId);
    }

    /** Fait d'une photo la couverture (ordre 0). */
    @Transactional
    public void definirCouverture(UUID logementId, UUID photoId, UUID utilisateurId) {
        acces.gestion(logementId, utilisateurId);
        PhotoLogement choisie = photo(logementId, photoId);
        List<PhotoLogement> liste = new ArrayList<>(photos.findByLogementIdOrderByOrdre(logementId));
        liste.remove(choisie);
        liste.add(0, choisie);
        for (int i = 0; i < liste.size(); i++) {
            liste.get(i).deplacer(i);
        }
    }

    /**
     * Lecture d'une photo : gestionnaire du logement, locataire actuel, porteur du lien de
     * partage ou logement visible dans la recherche publique.
     */
    @Transactional(readOnly = true)
    public Resource lirePhoto(UUID logementId, UUID photoId, UUID utilisateurId) {
        Logement l = acces.charger(logementId);
        boolean locataire = locations.findByLogementIdAndStatut(logementId, Location.Statut.ACTIVE)
                .map(x -> utilisateurId.equals(x.getLocataireId())).orElse(false);
        if (!acces.peutGerer(l, utilisateurId) && !locataire && !l.visibleDansLaRecherche()) {
            throw new RessourceIntrouvableException("Photo introuvable");
        }
        return stockage.lire(photo(logementId, photoId).getChemin());
    }

    /** Lecture d'une photo par le porteur du lien de partage (route publique, sans compte). */
    @Transactional(readOnly = true)
    public Resource lirePhotoPartagee(String jeton, UUID photoId) {
        Logement l = parJetonDePartage(jeton);
        return stockage.lire(photo(l.getId(), photoId).getChemin());
    }

    private PhotoLogement photo(UUID logementId, UUID photoId) {
        return photos.findById(photoId).filter(p -> p.getLogementId().equals(logementId))
                .orElseThrow(() -> new RessourceIntrouvableException("Photo introuvable"));
    }

    private void renumeroter(UUID logementId) {
        List<PhotoLogement> liste = photos.findByLogementIdOrderByOrdre(logementId);
        for (int i = 0; i < liste.size(); i++) {
            liste.get(i).deplacer(i);
        }
    }

    private static String nouveauJeton() {
        byte[] b = new byte[24];
        ALEATOIRE.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
