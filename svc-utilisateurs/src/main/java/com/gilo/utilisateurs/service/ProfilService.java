package com.gilo.utilisateurs.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.gilo.commun.Contacts;
import com.gilo.commun.erreur.AccesRefuseException;
import com.gilo.commun.erreur.AuthentificationRefuseeException;
import com.gilo.commun.erreur.ConflitException;
import com.gilo.commun.erreur.RessourceIntrouvableException;
import com.gilo.commun.evenements.PublicateurEvenements;
import com.gilo.commun.evenements.contrats.ContactModifie;
import com.gilo.commun.journal.Journal;
import com.gilo.commun.stockage.Images;
import com.gilo.commun.stockage.StockageFichiers;
import com.gilo.utilisateurs.entite.CodeVerification;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.repository.UtilisateurRepository;

/** Profil, photo et changement de téléphone ou d'e-mail (vérifié par code). */
@Service
public class ProfilService {

    private final UtilisateurRepository utilisateurs;
    private final CodesService codes;
    private final StockageFichiers stockage;
    private final PublicateurEvenements evenements;
    private final Journal journal;
    private final Clock horloge;

    ProfilService(UtilisateurRepository utilisateurs, CodesService codes, StockageFichiers stockage,
                  PublicateurEvenements evenements, Journal journal, Clock horloge) {
        this.utilisateurs = utilisateurs;
        this.codes = codes;
        this.stockage = stockage;
        this.evenements = evenements;
        this.journal = journal;
        this.horloge = horloge;
    }

    @Transactional(readOnly = true)
    public Utilisateur obtenir(UUID id) {
        return charger(id);
    }

    @Transactional
    public Utilisateur modifier(UUID id, String prenom, String nom, String ville, String quartier, String langue,
                                Utilisateur.Theme theme) {
        Utilisateur u = charger(id);
        u.modifierProfil(prenom, nom, ville, quartier, langue, theme);
        if (prenom != null || nom != null || langue != null) {
            annoncer(u);
        }
        return u;
    }

    @Transactional
    public Utilisateur changerPhoto(UUID id, MultipartFile fichier) {
        Utilisateur u = charger(id);
        byte[] contenu;
        try {
            contenu = fichier.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String ext = Images.verifier(fichier, contenu);
        String ancien = u.getPhotoChemin();
        u.changerPhoto(stockage.enregistrer("profils/" + id, UUID.randomUUID() + "." + ext, contenu));
        if (ancien != null) {
            stockage.supprimer(ancien);
        }
        return u;
    }

    @Transactional(readOnly = true)
    public Resource photo(UUID id) {
        Utilisateur u = charger(id);
        if (u.getPhotoChemin() == null) {
            throw new RessourceIntrouvableException("Aucune photo");
        }
        return stockage.lire(u.getPhotoChemin());
    }

    /** Étape 1 : un code est envoyé au nouveau contact. */
    @Transactional
    public UUID demanderChangementContact(UUID id, String nouveauContact) {
        Utilisateur u = charger(id);
        String contact = Contacts.normaliser(nouveauContact);
        boolean email = Contacts.estEmail(contact);
        if ((email ? utilisateurs.findByEmail(contact) : utilisateurs.findByTelephone(contact)).isPresent()) {
            throw new ConflitException("Ce contact est déjà utilisé");
        }
        return codes.envoyer(CodeVerification.Type.CHANGEMENT_CONTACT, id, contact, u.getLangue()).getId();
    }

    /** Étape 2 : le code reçu confirme le nouveau contact. */
    @Transactional(noRollbackFor = AuthentificationRefuseeException.class)
    public Utilisateur confirmerChangementContact(UUID id, UUID demandeId, String code) {
        CodeVerification c = codes.verifier(demandeId, CodeVerification.Type.CHANGEMENT_CONTACT, code);
        if (!id.equals(c.getUtilisateurId())) {
            throw new AccesRefuseException("Cette demande ne vous appartient pas");
        }
        Utilisateur u = charger(id);
        String contact = c.getContact();
        boolean email = Contacts.estEmail(contact);
        if ((email ? utilisateurs.findByEmail(contact) : utilisateurs.findByTelephone(contact)).isPresent()) {
            throw new ConflitException("Ce contact est déjà utilisé");
        }
        if (email) {
            u.changerEmail(contact);
        } else {
            u.changerTelephone(contact);
        }
        annoncer(u);
        journal.tracer(id, "CHANGEMENT_CONTACT", "utilisateur:" + id, email ? "email" : "telephone");
        return u;
    }

    private void annoncer(Utilisateur u) {
        evenements.publier(new ContactModifie(u.getId(), u.getPrenom(), u.getNom(), u.getTelephone(), u.getEmail(),
                u.getLangue()));
    }

    Utilisateur charger(UUID id) {
        return utilisateurs.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Utilisateur introuvable"));
    }

    Instant maintenant() {
        return Instant.now(horloge);
    }
}
