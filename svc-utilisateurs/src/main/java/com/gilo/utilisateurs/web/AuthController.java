package com.gilo.utilisateurs.web;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.gilo.commun.Pays;
import com.gilo.utilisateurs.service.ConnexionService;
import com.gilo.utilisateurs.service.InscriptionService;
import com.gilo.utilisateurs.service.JetonsService;
import com.gilo.utilisateurs.service.JetonsService.Jetons;
import com.gilo.utilisateurs.service.MotDePasseService;

/** Routes publiques d'authentification (aucun jeton exigé). */
@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    record Inscription(@Size(max = 20) String telephone, @Size(max = 160) String email,
                       @NotBlank @Size(max = 128) String motDePasse, @NotBlank @Size(max = 80) String prenom,
                       @NotBlank @Size(max = 80) String nom, @Pattern(regexp = "fr|en") String langue,
                       @AssertTrue(message = "L'acceptation des conditions est obligatoire") boolean consentement,
                       InscriptionService.Canal canal,
                       @Pattern(regexp = "[A-Za-z]{2}", message = "Code pays ISO à 2 lettres attendu (ex. CM)") String pays) {
    }

    record Verification(@NotNull UUID inscriptionId, @NotBlank String code, @Size(max = 80) String appareil) {
    }

    record Renvoi(@NotNull UUID inscriptionId, InscriptionService.Canal canal) {
    }

    record Connexion(@NotBlank String identifiant, @NotBlank String motDePasse, @Size(max = 80) String appareil) {
    }

    /** Soit les jetons, soit mfaRequis avec l'identifiant du défi à envoyer à /mfa/verification. */
    record ReponseConnexion(boolean mfaRequis, UUID defiMfa, String jetonAcces, String jetonRenouvellement,
                            Long expireDans, java.util.List<String> roles, UUID utilisateurId) {
        static ReponseConnexion de(Jetons j) {
            return new ReponseConnexion(false, null, j.jetonAcces(), j.jetonRenouvellement(), j.expireDans(),
                    j.roles(), j.utilisateurId());
        }
    }

    record VerificationMfa(@NotNull UUID defiMfa, @NotBlank String code) {
    }

    record Renouvellement(@NotBlank String jetonRenouvellement) {
    }

    record Oubli(@NotBlank String identifiant) {
    }

    record Reinitialisation(@NotNull UUID demandeId, @NotBlank String code, @NotBlank String nouveauMotDePasse) {
    }

    private final InscriptionService inscription;
    private final ConnexionService connexion;
    private final JetonsService jetons;
    private final MotDePasseService motDePasse;

    AuthController(InscriptionService inscription, ConnexionService connexion, JetonsService jetons,
                   MotDePasseService motDePasse) {
        this.inscription = inscription;
        this.connexion = connexion;
        this.jetons = jetons;
        this.motDePasse = motDePasse;
    }

    @PostMapping("/inscription")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, UUID> inscrire(@Valid @RequestBody Inscription i) {
        return Map.of("inscriptionId", inscription.inscrire(new InscriptionService.Demande(i.telephone(), i.email(),
                i.motDePasse(), i.prenom(), i.nom(), i.langue(), i.consentement(), i.canal(), i.pays())));
    }

    /** Pays proposés à l'inscription (code ISO, nom, indicatif), triés par nom dans la langue demandée. */
    @GetMapping("/pays")
    List<Pays.Entree> pays(@RequestParam(defaultValue = "fr") String langue) {
        return Pays.liste(langue);
    }

    /** Le compte est activé et une session est ouverte : l'utilisateur est connecté. */
    @PostMapping("/verification")
    ReponseConnexion verifier(@Valid @RequestBody Verification v) {
        return ReponseConnexion.de(inscription.verifier(v.inscriptionId(), v.code(), v.appareil()));
    }

    @PostMapping("/renvoi-code")
    Map<String, UUID> renvoyer(@Valid @RequestBody Renvoi r) {
        return Map.of("inscriptionId", inscription.renvoyerCode(r.inscriptionId(), r.canal()));
    }

    @PostMapping("/connexion")
    ReponseConnexion connecter(@Valid @RequestBody Connexion c) {
        ConnexionService.Resultat r = connexion.connecter(c.identifiant(), c.motDePasse(), c.appareil());
        return r.jetons() != null ? ReponseConnexion.de(r.jetons())
                : new ReponseConnexion(true, r.defiMfa(), null, null, null, null, null);
    }

    @PostMapping("/mfa/verification")
    ReponseConnexion mfa(@Valid @RequestBody VerificationMfa v) {
        return ReponseConnexion.de(connexion.validerMfa(v.defiMfa(), v.code()));
    }

    @PostMapping("/jetons/renouvellement")
    ReponseConnexion renouveler(@Valid @RequestBody Renouvellement r) {
        return ReponseConnexion.de(jetons.renouveler(r.jetonRenouvellement()));
    }

    @PostMapping("/deconnexion")
    ResponseEntity<Void> deconnecter(@Valid @RequestBody Renouvellement r) {
        jetons.deconnecter(r.jetonRenouvellement());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/mot-de-passe/oubli")
    @ResponseStatus(HttpStatus.ACCEPTED)
    Map<String, UUID> oubli(@Valid @RequestBody Oubli o) {
        return Map.of("demandeId", motDePasse.demander(o.identifiant()));
    }

    @PostMapping("/mot-de-passe/reinitialisation")
    ResponseEntity<Void> reinitialiser(@Valid @RequestBody Reinitialisation r) {
        motDePasse.reinitialiser(r.demandeId(), r.code(), r.nouveauMotDePasse());
        return ResponseEntity.noContent().build();
    }
}
