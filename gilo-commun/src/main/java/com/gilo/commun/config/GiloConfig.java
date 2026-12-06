package com.gilo.commun.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GiloConfig {

    /** Horloge de l'application, dans le fuseau de GILO (Africa/Douala par défaut). */
    @Bean
    public Clock horloge(@Value("${gilo.fuseau:Africa/Douala}") String fuseau) {
        return Clock.system(ZoneId.of(fuseau));
    }
}
