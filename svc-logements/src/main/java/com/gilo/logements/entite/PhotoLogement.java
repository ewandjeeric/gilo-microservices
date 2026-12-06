package com.gilo.logements.entite;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Photo d'un logement ; celle d'ordre 0 sert de couverture. */
@Entity
@Table(name = "photo_logement")
public class PhotoLogement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID logementId;

    @Column(nullable = false)
    private String chemin;

    @Column(nullable = false)
    private int ordre;

    protected PhotoLogement() {
    }

    public PhotoLogement(UUID logementId, String chemin, int ordre) {
        this.logementId = logementId;
        this.chemin = chemin;
        this.ordre = ordre;
    }

    public void deplacer(int ordre) { this.ordre = ordre; }

    public UUID getId() { return id; }
    public UUID getLogementId() { return logementId; }
    public String getChemin() { return chemin; }
    public int getOrdre() { return ordre; }
    public boolean isCouverture() { return ordre == 0; }
}
