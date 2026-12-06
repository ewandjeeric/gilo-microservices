package com.gilo.facturation.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Valeurs par défaut (gilo.facturation), modifiables logement par logement par le bailleur. */
@ConfigurationProperties("gilo.facturation")
record ProprietesFacturation(int joursEmissionAvant, int joursRappelAvant, boolean rappelJourMeme,
                             int joursPremiereRelance, int intervalleRelance, int facturesAvanceMax, String cron) {
}
