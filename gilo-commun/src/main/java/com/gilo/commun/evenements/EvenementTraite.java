package com.gilo.commun.evenements;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Identifiant d'un événement déjà traité : un événement reçu deux fois n'est appliqué qu'une fois. */
@Entity
@Table(name = "evenement_traite")
public class EvenementTraite {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private Instant traiteLe;

    protected EvenementTraite() {
    }

    public EvenementTraite(UUID id, String type, Instant traiteLe) {
        this.id = id;
        this.type = type;
        this.traiteLe = traiteLe;
    }
}
