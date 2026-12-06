package com.gilo.facturation.entite;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.gilo.commun.evenements.contrats.AlerteFacture;

/** Trace d'une alerte déclenchée : garantit un seul envoi par facture, type et jour. */
@Entity
@Table(name = "alerte_envoyee")
public class AlerteEnvoyee {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID factureId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AlerteFacture.Type type;

    @Column(nullable = false)
    private LocalDate jour;

    protected AlerteEnvoyee() {
    }

    public AlerteEnvoyee(UUID factureId, AlerteFacture.Type type, LocalDate jour) {
        this.factureId = factureId;
        this.type = type;
        this.jour = jour;
    }
}
