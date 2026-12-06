package com.gilo.commun.stockage;

import org.springframework.core.io.Resource;

/**
 * Stockage des photos et des PDF. Implémentation locale en phase 1 (volume chiffré du VPS),
 * remplaçable par un stockage objet compatible S3 en phase 2.
 */
public interface StockageFichiers {

    /** Enregistre le contenu et renvoie son chemin relatif, à conserver en base. */
    String enregistrer(String dossier, String nomFichier, byte[] contenu);

    Resource lire(String chemin);

    void supprimer(String chemin);
}
