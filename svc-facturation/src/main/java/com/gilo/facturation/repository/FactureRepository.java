package com.gilo.facturation.repository;

import com.gilo.facturation.entite.Facture;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.gilo.facturation.entite.StatutFacture;

public interface FactureRepository extends JpaRepository<Facture, UUID> {

    List<Facture> findByLogementIdOrderByPeriodeDebutDesc(UUID logementId);

    List<Facture> findByLocationIdInOrderByPeriodeDebutDesc(Collection<UUID> locationIds);

    /** Factures ouvertes du logement, verrouillées pendant l'imputation d'un paiement. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select f from Facture f where f.logementId = :logementId and f.statut in :statuts
            order by f.dateEcheance asc, f.periodeDebut asc
            """)
    List<Facture> ouvertesPourMiseAJour(UUID logementId, Collection<StatutFacture> statuts);

    @Query("""
            select f from Facture f where f.logementId = :logementId and f.statut <> com.gilo.facturation.entite.StatutFacture.ANNULEE
            order by f.periodeDebut desc limit 1
            """)
    Optional<Facture> derniere(UUID logementId);

    boolean existsByLogementIdAndPeriodeDebutAndStatutNot(UUID logementId, LocalDate periodeDebut, StatutFacture statut);

    List<Facture> findByStatutIn(Collection<StatutFacture> statuts);
}
