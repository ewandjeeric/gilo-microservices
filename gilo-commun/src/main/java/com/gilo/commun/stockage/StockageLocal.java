package com.gilo.commun.stockage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.nio.file.FileAlreadyExistsException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.gilo.commun.erreur.RessourceIntrouvableException;

@Component
@ConditionalOnProperty("gilo.stockage.racine")
class StockageLocal implements StockageFichiers {

    private static final Logger LOG = LoggerFactory.getLogger(StockageLocal.class);

    /** Nom des fichiers : date et heure du chargement, à la milliseconde (fuseau de GILO). */
    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");

    private final Path racine;
    private final Clock horloge;

    StockageLocal(@Value("${gilo.stockage.racine}") String racine, Clock horloge) throws IOException {
        this.racine = Path.of(racine).toAbsolutePath().normalize();
        this.horloge = horloge;
        Files.createDirectories(this.racine);
        LOG.info("Stockage des fichiers dans {} : un répertoire par objet, fichiers nommés aaaaMMjj-HHmmss-SSS.<ext>",
                this.racine);
    }

    /**
     * Range le fichier dans le répertoire de l'objet (un par logement, un par profil), sous un nom
     * horodaté : logements/3f2c…/20261208-144512-123.jpg. Si deux fichiers arrivent dans la même
     * milliseconde, le second reçoit un suffixe (-1, -2…) : aucun fichier n'est jamais écrasé.
     * Le chemin renvoyé est enregistré en base : les fichiers déjà stockés ailleurs restent lisibles.
     */
    @Override
    public String enregistrer(String dossier, String extension, byte[] contenu) {
        if (extension != null && !extension.matches("[A-Za-z0-9]{1,10}")) {
            throw new IllegalArgumentException("Extension de fichier invalide : " + extension);
        }
        String base = dossier + "/" + LocalDateTime.now(horloge).format(HORODATAGE);
        String suffixe = extension == null || extension.isBlank() ? "" : "." + extension;
        for (int n = 0; n < 100; n++) {
            Path cible = resoudre(base + (n == 0 ? "" : "-" + n) + suffixe);
            try {
                Files.createDirectories(cible.getParent());
                Files.write(cible, contenu, StandardOpenOption.CREATE_NEW);
                return racine.relativize(cible).toString().replace('\\', '/');
            } catch (FileAlreadyExistsException e) {
                // même milliseconde : on essaie le suffixe suivant
            } catch (IOException e) {
                throw new UncheckedIOException("Écriture impossible : " + cible, e);
            }
        }
        throw new IllegalStateException("Impossible de nommer le fichier dans " + dossier);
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
