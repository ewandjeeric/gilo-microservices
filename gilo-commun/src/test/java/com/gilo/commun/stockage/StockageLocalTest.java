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

    /** 7 décembre 2026 à 23 h 30 UTC : 8 décembre à 0 h 30 à Douala (UTC+1). */
    private final Clock horloge = Clock.fixed(Instant.parse("2026-12-07T23:30:00Z"), ZoneId.of("Africa/Douala"));

    @Test
    void unRepertoireParObjetEtUnNomHorodate() throws Exception {
        StockageLocal stockage = new StockageLocal(racine.toString(), horloge);
        String chemin = stockage.enregistrer("logements/3f2c", "jpg", new byte[] {1, 2, 3});
        assertEquals("logements/3f2c/20261208-003000-000.jpg", chemin);
        assertTrue(Files.isRegularFile(racine.resolve(chemin)));
        assertArrayEquals(new byte[] {1, 2, 3}, stockage.lire(chemin).getContentAsByteArray());
    }

    @Test
    void memeMillisecondeSansEcrasement() throws Exception {
        StockageLocal stockage = new StockageLocal(racine.toString(), horloge);
        String premier = stockage.enregistrer("profils/7b41", "png", new byte[] {1});
        String second = stockage.enregistrer("profils/7b41", "png", new byte[] {2});
        assertEquals("profils/7b41/20261208-003000-000.png", premier);
        assertEquals("profils/7b41/20261208-003000-000-1.png", second);
        assertArrayEquals(new byte[] {1}, Files.readAllBytes(racine.resolve(premier)));
    }

    @Test
    void refuseDeSortirDeLaRacine() throws Exception {
        StockageLocal stockage = new StockageLocal(racine.toString(), horloge);
        assertThrows(IllegalArgumentException.class, () -> stockage.lire("../secret.txt"));
        assertThrows(IllegalArgumentException.class, () -> stockage.enregistrer("../autre", "jpg", new byte[] {1}));
    }
}
