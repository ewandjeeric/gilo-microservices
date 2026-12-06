package com.gilo.commun.evenements;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Événement à publier (motif « outbox ») : écrit dans la même transaction que la donnée métier,
 * puis relayé vers RabbitMQ. Un événement n'est donc jamais perdu ni publié pour une opération
 * annulée.
 */
@Entity
@Table(name = "evenement_sortant")
public class EvenementSortant {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String cleRoutage;

    @Column(nullable = false, columnDefinition = "text")
    private String contenu;

    private String correlation;

    @Column(nullable = false)
    private Instant creeLe;

    private Instant publieLe;

    @Column(nullable = false)
    private int tentatives;

    private String derniereErreur;

    protected EvenementSortant() {
    }

    public EvenementSortant(String type, String cleRoutage, String contenu, String correlation, Instant creeLe) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.cleRoutage = cleRoutage;
        this.contenu = contenu;
        this.correlation = correlation;
        this.creeLe = creeLe;
    }

    public void publie(Instant le) {
        this.publieLe = le;
        this.tentatives++;
        this.derniereErreur = null;
    }

    public void echec(String erreur) {
        this.tentatives++;
        this.derniereErreur = erreur == null ? null : erreur.substring(0, Math.min(250, erreur.length()));
    }

    public UUID getId() { return id; }
    public String getType() { return type; }
    public String getCleRoutage() { return cleRoutage; }
    public String getContenu() { return contenu; }
    public String getCorrelation() { return correlation; }
    public Instant getCreeLe() { return creeLe; }
    public Instant getPublieLe() { return publieLe; }
    public int getTentatives() { return tentatives; }
}
