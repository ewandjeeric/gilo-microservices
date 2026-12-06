package com.gilo.notifications.entite;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Message adressé à une personne sur un canal, avec son état d'envoi. */
@Entity
@Table(name = "notification")
public class Notification {

    public enum Statut { EN_ATTENTE, ENVOYEE, ECHEC, ABANDONNEE }

    public static final String MASQUE = "[contenu masqué après envoi]";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Utilisateur inscrit, vide pour un contact externe (code d'inscription, invitation). */
    private UUID destinataireId;

    /** Téléphone ou e-mail pour SMS et e-mail. */
    private String contact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Canal canal;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String titre;

    @Column(nullable = false, length = 1000)
    private String message;

    /** Référence de l'objet concerné, pour l'ouvrir depuis l'application (ex. facture:uuid). */
    private String lien;

    /** Contenu confidentiel (code de vérification) : masqué une fois envoyé. */
    @Column(nullable = false)
    private boolean sensible;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut = Statut.EN_ATTENTE;

    @Column(nullable = false)
    private int tentatives;

    private String derniereErreur;

    @Column(nullable = false)
    private boolean lue;

    @Column(nullable = false)
    private Instant creeLe;

    private Instant envoyeeLe;

    protected Notification() {
    }

    public Notification(UUID destinataireId, String contact, Canal canal, String type, String titre, String message,
                 String lien, boolean sensible, Instant creeLe) {
        this.destinataireId = destinataireId;
        this.contact = contact;
        this.canal = canal;
        this.type = type;
        this.titre = titre;
        this.message = message;
        this.lien = lien;
        this.sensible = sensible;
        this.creeLe = creeLe;
        if (canal == Canal.IN_APP) {
            // Le centre de notifications de l'application est le canal : rien à transmettre
            this.statut = Statut.ENVOYEE;
            this.envoyeeLe = creeLe;
        }
    }

    public void reussite(Instant le) {
        statut = Statut.ENVOYEE;
        envoyeeLe = le;
        tentatives++;
        derniereErreur = null;
        if (sensible) {
            message = MASQUE;
        }
    }

    public void echec(String erreur, int tentativesMax) {
        tentatives++;
        derniereErreur = erreur == null ? null : erreur.substring(0, Math.min(erreur.length(), 250));
        statut = tentatives >= tentativesMax ? Statut.ABANDONNEE : Statut.ECHEC;
        if (statut == Statut.ABANDONNEE && sensible) {
            message = MASQUE;
        }
    }

    public void marquerLue() {
        lue = true;
    }

    public UUID getId() { return id; }
    public UUID getDestinataireId() { return destinataireId; }
    public String getContact() { return contact; }
    public Canal getCanal() { return canal; }
    public String getType() { return type; }
    public String getTitre() { return titre; }
    public String getMessage() { return message; }
    public String getLien() { return lien; }
    public Statut getStatut() { return statut; }
    public int getTentatives() { return tentatives; }
    public boolean isLue() { return lue; }
    public Instant getCreeLe() { return creeLe; }
    public Instant getEnvoyeeLe() { return envoyeeLe; }
}
