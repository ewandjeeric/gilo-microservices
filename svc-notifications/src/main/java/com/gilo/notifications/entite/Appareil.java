package com.gilo.notifications.entite;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Téléphone enregistré pour recevoir les notifications push (jeton FCM). */
@Entity
@Table(name = "appareil")
public class Appareil {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID utilisateurId;

    @Column(nullable = false, unique = true, length = 512)
    private String jetonPush;

    @Column(nullable = false)
    private String plateforme;

    /** Nom explicite : la convention de nommage donnerait « misajour_le » (pas de _ avant le « A » isolé). */
    @Column(name = "mis_a_jour_le", nullable = false)
    private Instant misAJourLe;

    protected Appareil() {
    }

    public Appareil(UUID utilisateurId, String jetonPush, String plateforme, Instant le) {
        this.utilisateurId = utilisateurId;
        this.jetonPush = jetonPush;
        this.plateforme = plateforme;
        this.misAJourLe = le;
    }

    /** Un jeton passe à un autre compte si l'on se connecte avec un autre compte sur le même téléphone. */
    public void rattacher(UUID utilisateurId, String plateforme, Instant le) {
        this.utilisateurId = utilisateurId;
        this.plateforme = plateforme;
        this.misAJourLe = le;
    }

    public UUID getUtilisateurId() { return utilisateurId; }
    public String getJetonPush() { return jetonPush; }
}
