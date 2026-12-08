package com.gilo.utilisateurs.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.gilo.commun.securite.Identite;
import com.gilo.utilisateurs.entite.Utilisateur;
import com.gilo.utilisateurs.service.MfaService;
import com.gilo.utilisateurs.service.MotDePasseService;
import com.gilo.utilisateurs.service.ProfilService;

/** Compte de l'utilisateur connecté : profil, photo, contact, mot de passe et MFA. */
@RestController
@RequestMapping("/api/v1/moi")
class ProfilController {

    record ProfilVue(UUID id, String prenom, String nom, String telephone, String email, String ville,
                     String quartier, String langue, String pays, Utilisateur.Theme theme, boolean photo, Set<String> roles,
                     boolean mfaActive, Instant creeLe) {
        static ProfilVue de(Utilisateur u) {
            return new ProfilVue(u.getId(), u.getPrenom(), u.getNom(), u.getTelephone(), u.getEmail(), u.getVille(),
                    u.getQuartier(), u.getLangue(), u.getPays(), u.getTheme(), u.getPhotoChemin() != null, u.getRoles(),
                    u.isMfaActive(), u.getCreeLe());
        }
    }

    record Modification(@Size(max = 80) String prenom, @Size(max = 80) String nom, @Size(max = 80) String ville,
                        @Size(max = 80) String quartier, @Pattern(regexp = "fr|en") String langue,
                        Utilisateur.Theme theme) {
    }

    record NouveauContact(@NotBlank String contact) {
    }

    record ConfirmationContact(@NotNull UUID demandeId, @NotBlank String code) {
    }

    record ChangementMotDePasse(@NotBlank String actuel, @NotBlank String nouveau) {
    }

    record Code(@NotBlank String code) {
    }

    private final ProfilService profils;
    private final MotDePasseService motDePasse;
    private final MfaService mfa;

    ProfilController(ProfilService profils, MotDePasseService motDePasse, MfaService mfa) {
        this.profils = profils;
        this.motDePasse = motDePasse;
        this.mfa = mfa;
    }

    @GetMapping
    ProfilVue moi() {
        return ProfilVue.de(profils.obtenir(Identite.idCourant()));
    }

    @PatchMapping
    ProfilVue modifier(@Valid @RequestBody Modification m) {
        return ProfilVue.de(profils.modifier(Identite.idCourant(), m.prenom(), m.nom(), m.ville(), m.quartier(),
                m.langue(), m.theme()));
    }

    @PostMapping(path = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ProfilVue photo(@RequestParam("fichier") MultipartFile fichier) {
        return ProfilVue.de(profils.changerPhoto(Identite.idCourant(), fichier));
    }

    @GetMapping("/photo")
    ResponseEntity<Resource> lirePhoto() {
        Resource r = profils.photo(Identite.idCourant());
        String nom = r.getFilename() == null ? "" : r.getFilename();
        return ResponseEntity.ok().contentType(nom.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG).body(r);
    }

    @PostMapping("/contact")
    @ResponseStatus(HttpStatus.ACCEPTED)
    Map<String, UUID> changerContact(@Valid @RequestBody NouveauContact n) {
        return Map.of("demandeId", profils.demanderChangementContact(Identite.idCourant(), n.contact()));
    }

    @PostMapping("/contact/verification")
    ProfilVue confirmerContact(@Valid @RequestBody ConfirmationContact c) {
        return ProfilVue.de(profils.confirmerChangementContact(Identite.idCourant(), c.demandeId(), c.code()));
    }

    /** Toutes les sessions sont fermées : l'application doit reconnecter l'utilisateur. */
    @PostMapping("/mot-de-passe")
    ResponseEntity<Void> changerMotDePasse(@Valid @RequestBody ChangementMotDePasse c) {
        motDePasse.changer(Identite.idCourant(), c.actuel(), c.nouveau());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/mfa/activation")
    MfaService.Configuration activerMfa() {
        return mfa.preparer(Identite.idCourant());
    }

    /** Retourne les codes de secours, affichés une seule fois. */
    @PostMapping("/mfa/confirmation")
    Map<String, List<String>> confirmerMfa(@Valid @RequestBody Code c) {
        return Map.of("codesSecours", mfa.confirmer(Identite.idCourant(), c.code()));
    }

    @PostMapping("/mfa/desactivation")
    ResponseEntity<Void> desactiverMfa(@Valid @RequestBody Code c) {
        mfa.desactiver(Identite.idCourant(), c.code());
        return ResponseEntity.noContent().build();
    }
}
