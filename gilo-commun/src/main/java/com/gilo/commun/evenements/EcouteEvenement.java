package com.gilo.commun.evenements;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marque une méthode qui traite un événement reçu d'un autre service. La méthode prend un seul
 * paramètre : l'enregistrement de l'événement (package contrats), dont le nom simple est le type.
 * Elle s'exécute dans une transaction, une seule fois par événement.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface EcouteEvenement {

    /** Type à écouter, si différent du nom de la classe du paramètre (ex. RappelEcheance pour AlerteFacture). */
    String[] types() default {};
}
