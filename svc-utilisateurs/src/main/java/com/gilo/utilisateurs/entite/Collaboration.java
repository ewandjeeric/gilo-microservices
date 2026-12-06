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
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import com.gilo.commun.erreur.RegleMetierException;

/**
 * Délégation d'un bailleur à un collaborateur, limitée aux logements confiés. Le collaborateur
 * ne peut ni supprimer ni désactiver un logement, ni inviter d'autres collaborateurs.
 */
@Entity
@Table(name = "collaboration")
public class Collaboration {

    public enum Statut { INVITE, ACTIF, EXPIRE, RETIRE }

    public enum Fonction { CONCIERGE, GESTIONNAIRE_DELEGUE, AUTRE }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID bailleurId;

    private UUID collaborateurId;

    @Column(nullable = false)
    private String contactInvite;

    private String prenom;
    private String nom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Fonction fonction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut = Statut.INVITE;

    @Column(nullable = false, unique = true)
    private String jeton;

    @Column(nullable = false)
    private Instant expireLe;

    @Column(nullable = false)
    private Instant creeLe;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "collaboration_logement",
            joinColumns = @JoinColumn(name = "collaboration_id"))
    @Column(name = "logement_id", nullable = false)
    private Set<UUID> logements = new HashSet<>();

    protected Collaboration() {
    }

    public Collaboration(UUID bailleurId, String contactInvite, String prenom, String nom, Fonction fonction,
                  Set<UUID> logements, String jeton, Instant expireLe, Instant creeLe) {
        this.bailleurId = bailleurId;
        this.contactInvite = contactInvite;
        this.prenom = prenom;
        this.nom = nom;
        this.fonction = fonction;
        this.logements = new HashSet<>(logements);
        this.jeton = jeton;
        this.expireLe = expireLe;
        this.creeLe = creeLe;
    }

    public void accepter(UUID collaborateurId, Instant maintenant) {
        if (statut != Statut.INVITE) {
            throw new RegleMetierException("Cette invitation n'est plus valable");
        }
        if (maintenant.isAfter(expireLe)) {
            statut = Statut.EXPIRE;
            throw new RegleMetierException("Cette invitation a expiré");
        }
        if (collaborateurId.equals(bailleurId)) {
            throw new RegleMetierException("Vous ne pouvez pas être votre propre collaborateur");
        }
        this.collaborateurId = collaborateurId;
        this.statut = Statut.ACTIF;
    }

    public void retirer() {
        this.statut = Statut.RETIRE;
    }

    public void modifierLogements(Set<UUID> logements) {
        this.logements.clear();
        this.logements.addAll(logements);
    }

    public UUID getId() { return id; }
    public UUID getBailleurId() { return bailleurId; }
    public UUID getCollaborateurId() { return collaborateurId; }
    public String getContactInvite() { return contactInvite; }
    public String getPrenom() { return prenom; }
    public String getNom() { return nom; }
    public Fonction getFonction() { return fonction; }
    public Statut getStatut() { return statut; }
    public String getJeton() { return jeton; }
    public Instant getExpireLe() { return expireLe; }
    public Instant getCreeLe() { return creeLe; }
    public Set<UUID> getLogements() { return logements; }
}
