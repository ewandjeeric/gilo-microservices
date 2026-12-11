package com.gilo.utilisateurs.entite;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/** Compte d'une personne : identité, mot de passe haché, rôles, état de sécurité et préférences. */
@Entity
@Table(name = "utilisateur")
public class Utilisateur {

    public enum Statut { EN_ATTENTE, ACTIF, SUSPENDU }

    public enum Theme { CLAIR, SOMBRE }

    public static final int ECHECS_MAX = 5;

    @Id
    private UUID id;

    @Version
    private long version;

    private String prenom;
    private String nom;

    @Column(unique = true)
    private String telephone;

    @Column(unique = true)
    private String email;

    @Column(nullable = false)
    private String motDePasseHache;

    private String ville;
    private String quartier;

    @Column(nullable = false)
    private String langue = "fr";

    /** Pays choisi à l'inscription (ISO 3166-1 alpha-2), qui donne l'indicatif du téléphone. */
    @Column(nullable = false, length = 2)
    private String pays = "CM";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Theme theme = Theme.CLAIR;

    private String photoChemin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut = Statut.EN_ATTENTE;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "utilisateur_role", joinColumns = @JoinColumn(name = "utilisateur_id"))
    @Column(name = "role")
    private Set<String> roles = new HashSet<>();

    @Column(nullable = false)
    private int echecsConnexion;

    /** Ancien verrou temporaire (15 min) : plus posé, encore respecté pour les comptes verrouillés avant. */
    private Instant verrouilleJusqua;

    /** Bloqué après {@link #ECHECS_MAX} mots de passe faux, jusqu'à ce qu'un nouveau mot de passe soit défini. */
    @Column(nullable = false)
    private boolean bloque;

    /** Secret TOTP chiffré (AES-GCM) ; vide tant que le MFA n'a jamais été configuré. */
    private String mfaSecretChiffre;

    @Column(nullable = false)
    private boolean mfaActive;

    private Instant consentementLe;
    private Instant motDePasseModifieLe;
    private Instant derniereConnexionLe;

    @Column(nullable = false)
    private Instant creeLe;

    protected Utilisateur() {
    }

    public Utilisateur(String prenom, String nom, String telephone, String email, String motDePasseHache,
                       String langue, String pays, Instant consentementLe, Instant creeLe) {
        this.id = UUID.randomUUID();
        this.prenom = prenom;
        this.nom = nom;
        this.telephone = telephone;
        this.email = email;
        this.motDePasseHache = motDePasseHache;
        this.langue = langue == null ? "fr" : langue;
        this.pays = pays == null ? "CM" : pays;
        this.consentementLe = consentementLe;
        this.motDePasseModifieLe = creeLe;
        this.creeLe = creeLe;
    }

    public void activer(Set<String> rolesInitiaux) {
        this.statut = Statut.ACTIF;
        this.roles.addAll(rolesInitiaux);
    }

    public void ajouterRole(String role) {
        roles.add(role);
    }

    public boolean estVerrouille(Instant maintenant) {
        return bloque || verrouilleJusqua != null && maintenant.isBefore(verrouilleJusqua);
    }

    /** Échec de connexion ; au cinquième, le compte est bloqué jusqu'à la réinitialisation du mot de passe. */
    public boolean echecConnexion(Instant maintenant) {
        echecsConnexion++;
        if (echecsConnexion >= ECHECS_MAX) {
            bloque = true;
            echecsConnexion = 0;
            return true;
        }
        return false;
    }

    public void connexionReussie(Instant maintenant) {
        echecsConnexion = 0;
        verrouilleJusqua = null;
        derniereConnexionLe = maintenant;
    }

    public void changerMotDePasse(String hache, Instant maintenant) {
        this.motDePasseHache = hache;
        this.motDePasseModifieLe = maintenant;
        this.echecsConnexion = 0;
        this.verrouilleJusqua = null;
        this.bloque = false;
    }

    public void modifierProfil(String prenom, String nom, String ville, String quartier, String langue, Theme theme) {
        if (prenom != null) this.prenom = prenom;
        if (nom != null) this.nom = nom;
        if (ville != null) this.ville = ville;
        if (quartier != null) this.quartier = quartier;
        if (langue != null) this.langue = langue;
        if (theme != null) this.theme = theme;
    }

    public void changerTelephone(String telephone) { this.telephone = telephone; }
    public void changerEmail(String email) { this.email = email; }
    public void changerPhoto(String chemin) { this.photoChemin = chemin; }

    public void preparerMfa(String secretChiffre) {
        this.mfaSecretChiffre = secretChiffre;
        this.mfaActive = false;
    }

    public void activerMfa() { this.mfaActive = true; }

    public void desactiverMfa() {
        this.mfaActive = false;
        this.mfaSecretChiffre = null;
    }

    public void suspendre() { this.statut = Statut.SUSPENDU; }

    public String nomComplet() {
        String n = ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim();
        return n.isEmpty() ? (telephone != null ? telephone : email) : n;
    }

    public UUID getId() { return id; }
    public String getPrenom() { return prenom; }
    public String getNom() { return nom; }
    public String getTelephone() { return telephone; }
    public String getEmail() { return email; }
    public String getMotDePasseHache() { return motDePasseHache; }
    public String getVille() { return ville; }
    public String getQuartier() { return quartier; }
    public String getLangue() { return langue; }
    public String getPays() { return pays; }
    public Theme getTheme() { return theme; }
    public String getPhotoChemin() { return photoChemin; }
    public Statut getStatut() { return statut; }
    public Set<String> getRoles() { return Set.copyOf(roles); }
    public Instant getVerrouilleJusqua() { return verrouilleJusqua; }
    public String getMfaSecretChiffre() { return mfaSecretChiffre; }
    public boolean isMfaActive() { return mfaActive; }
    public Instant getConsentementLe() { return consentementLe; }
    public Instant getMotDePasseModifieLe() { return motDePasseModifieLe; }
    public Instant getDerniereConnexionLe() { return derniereConnexionLe; }
    public Instant getCreeLe() { return creeLe; }
}
