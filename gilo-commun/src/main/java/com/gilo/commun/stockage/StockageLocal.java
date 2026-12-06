package com.gilo.commun.stockage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.gilo.commun.erreur.RessourceIntrouvableException;

@Component
@ConditionalOnProperty("gilo.stockage.racine")
class StockageLocal implements StockageFichiers {

    private final Path racine;

    StockageLocal(@Value("${gilo.stockage.racine}") String racine) throws IOException {
        this.racine = Path.of(racine).toAbsolutePath().normalize();
        Files.createDirectories(this.racine);
    }

    @Override
    public String enregistrer(String dossier, String nomFichier, byte[] contenu) {
        Path cible = resoudre(dossier + "/" + nomFichier);
        try {
            Files.createDirectories(cible.getParent());
            Files.write(cible, contenu, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Écriture impossible : " + cible, e);
        }
        return racine.relativize(cible).toString().replace('\\', '/');
    }

    @Override
    public Resource lire(String chemin) {
        Path p = resoudre(chemin);
        if (!Files.isRegularFile(p)) {
            throw new RessourceIntrouvableException("Fichier introuvable");
        }
        return new FileSystemResource(p);
    }

    @Override
    public void supprimer(String chemin) {
        try {
            Files.deleteIfExists(resoudre(chemin));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Empêche toute sortie du dossier racine (« ../ »). */
    private Path resoudre(String chemin) {
        Path p = racine.resolve(chemin).normalize();
        if (!p.startsWith(racine)) {
            throw new IllegalArgumentException("Chemin de fichier invalide");
        }
        return p;
    }
}
