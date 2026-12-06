package com.gilo.commun.stockage;

import java.util.Locale;
import java.util.Set;

import org.springframework.web.multipart.MultipartFile;

import com.gilo.commun.erreur.RegleMetierException;

/** Contrôle des images déposées : type JPG ou PNG, vérifié sur les premiers octets. */
public final class Images {

    private static final Set<String> EXTENSIONS = Set.of("jpg", "jpeg", "png");
    private static final long TAILLE_MAX = 5L * 1024 * 1024;

    private Images() {
    }

    /** @return l'extension normalisée (jpg ou png) */
    public static String verifier(MultipartFile fichier, byte[] contenu) {
        if (contenu.length == 0 || contenu.length > TAILLE_MAX) {
            throw new RegleMetierException("Image vide ou supérieure à 5 Mo");
        }
        String nom = fichier.getOriginalFilename() == null ? "" : fichier.getOriginalFilename();
        String ext = nom.contains(".") ? nom.substring(nom.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        boolean png = contenu.length > 4 && (contenu[0] & 0xFF) == 0x89 && contenu[1] == 'P' && contenu[2] == 'N' && contenu[3] == 'G';
        boolean jpg = contenu.length > 3 && (contenu[0] & 0xFF) == 0xFF && (contenu[1] & 0xFF) == 0xD8;
        if (!EXTENSIONS.contains(ext) || !(png || jpg)) {
            throw new RegleMetierException("Seules les images JPG ou PNG sont acceptées");
        }
        return png ? "png" : "jpg";
    }
}
