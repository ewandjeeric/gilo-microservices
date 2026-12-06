package com.gilo.facturation.repository;

import com.gilo.facturation.entite.AlerteEnvoyee;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.commun.evenements.contrats.AlerteFacture;

public interface AlerteEnvoyeeRepository extends JpaRepository<AlerteEnvoyee, UUID> {

    boolean existsByFactureIdAndTypeAndJour(UUID factureId, AlerteFacture.Type type, LocalDate jour);
}
