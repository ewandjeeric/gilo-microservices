package com.gilo.commun.journal;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Journal d'activité : connexions, paiements, annulations, changements de droits. */
@Service
public class Journal {

    private final JournalActiviteRepository depot;
    private final Clock horloge;

    Journal(JournalActiviteRepository depot, Clock horloge) {
        this.depot = depot;
        this.horloge = horloge;
    }

    /** Écrit dans la transaction en cours : la trace disparaît si l'action échoue. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void tracer(UUID acteur, String action, String objet, String detail) {
        depot.save(new JournalActivite(acteur, action, objet, detail, Instant.now(horloge)));
    }
}
