package com.gilo.commun.journal;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Trace d'une action sensible. Ajout seul : jamais modifiée ni supprimée. */
@Entity
@Table(name = "journal_activite")
public class JournalActivite {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID acteur;

    @Column(nullable = false)
    private String action;

    @Column(nullable = false)
    private String objet;

    private String detail;

    @Column(nullable = false)
    private Instant horodatage;

    protected JournalActivite() {
    }

    JournalActivite(UUID acteur, String action, String objet, String detail, Instant horodatage) {
        this.acteur = acteur;
        this.action = action;
        this.objet = objet;
        this.detail = detail;
        this.horodatage = horodatage;
    }

    public UUID getId() { return id; }
    public UUID getActeur() { return acteur; }
    public String getAction() { return action; }
    public String getObjet() { return objet; }
    public String getDetail() { return detail; }
    public Instant getHorodatage() { return horodatage; }
}
