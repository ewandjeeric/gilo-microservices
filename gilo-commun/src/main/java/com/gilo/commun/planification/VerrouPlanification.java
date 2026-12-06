package com.gilo.commun.planification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Garantit qu'une tâche planifiée ne s'exécute que sur une seule instance à la fois, grâce à un
 * verrou consultatif PostgreSQL libéré automatiquement à la fin de la transaction.
 * Utile dès que plusieurs instances de l'application tourneront derrière un répartiteur.
 */
@Component
public class VerrouPlanification {

    private static final Logger LOG = LoggerFactory.getLogger(VerrouPlanification.class);

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    VerrouPlanification(JdbcTemplate jdbc, TransactionTemplate transaction) {
        this.jdbc = jdbc;
        this.transaction = transaction;
    }

    public void executerSiLibre(String nomTache, Runnable tache) {
        transaction.executeWithoutResult(statut -> {
            Boolean obtenu = jdbc.queryForObject("select pg_try_advisory_xact_lock(hashtext(?))", Boolean.class, nomTache);
            if (Boolean.TRUE.equals(obtenu)) {
                tache.run();
            } else {
                LOG.info("Tâche {} déjà en cours sur une autre instance", nomTache);
            }
        });
    }
}
