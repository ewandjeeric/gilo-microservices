package com.gilo.commun.stockage;

import org.springframework.core.io.Resource;

/**
 * Stockage des photos et des PDF. Implémentation locale en phase 1 (volume chiffré du VPS),
 * remplaçable par un stockage objet compatible S3 en phase 2.
 */
public interface StockageFichiers {

    /**
     * Enregistre le contenu dans le répertoire donné, sous un nom horodaté
     * (ex. logements/3f2c…/20261208-144512-123.jpg), et renvoie son chemin relatif, à conserver en base.
     *
     * @param dossier   répertoire propre à l'objet, ex. « logements/{id} » ou « profils/{id} »
     * @param extension extension sans le point, ex. « jpg »
     */
    String enregistrer(String dossier, String extension, byte[] contenu);

    Resource lire(String chemin);

    void supprimer(String chemin);
}
