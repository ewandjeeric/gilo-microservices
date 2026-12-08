package com.gilo.commun.stockage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.time.LocalDate;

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
    private final Clock horloge;

    StockageLocal(@Value("${gilo.stockage.racine}") String racine, Clock horloge) throws IOException {
        this.racine = Path.of(racine).toAbsolutePath().normalize();
        this.horloge = horloge;
        Files.createDirectories(this.racine);
    }

    /**
     * Range le fichier dans catégorie/année/mois/jour (date du jour dans le fuseau de GILO), par
     * exemple logements/2026/12/08/3f2c….jpg. Le chemin renvoyé est enregistré en base : les
     * fichiers déjà stockés ailleurs restent lisibles.
     */
    @Override
    public String enregistrer(String categorie, String nomFichier, byte[] contenu) {
        LocalDate jour = LocalDate.now(horloge);
        Path cible = resoudre(String.format("%s/%04d/%02d/%02d/%s", categorie, jour.getYear(),
                jour.getMonthValue(), jour.getDayOfMonth(), nomFichier));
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
