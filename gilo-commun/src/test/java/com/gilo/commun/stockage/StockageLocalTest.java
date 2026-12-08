package com.gilo.commun.stockage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class StockageLocalTest {

    @TempDir
    Path racine;

    /** 7 décembre 2026 à 23 h 30 UTC : déjà le 8 décembre à Douala (UTC+1). */
    private final Clock horloge = Clock.fixed(Instant.parse("2026-12-07T23:30:00Z"), ZoneId.of("Africa/Douala"));

    @Test
    void rangeDansCategorieAnneeMoisJour() throws Exception {
        StockageLocal stockage = new StockageLocal(racine.toString(), horloge);
        String chemin = stockage.enregistrer("logements", "photo.jpg", new byte[] {1, 2, 3});
        assertEquals("logements/2026/12/08/photo.jpg", chemin);
        assertTrue(Files.isRegularFile(racine.resolve("logements/2026/12/08/photo.jpg")));
        assertArrayEquals(new byte[] {1, 2, 3}, stockage.lire(chemin).getContentAsByteArray());
    }

    @Test
    void refuseDeSortirDeLaRacine() throws Exception {
        StockageLocal stockage = new StockageLocal(racine.toString(), horloge);
        assertThrows(IllegalArgumentException.class, () -> stockage.lire("../secret.txt"));
    }
}
