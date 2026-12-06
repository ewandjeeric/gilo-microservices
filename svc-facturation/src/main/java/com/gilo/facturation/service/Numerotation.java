package com.gilo.facturation.service;

import java.time.Clock;
import java.time.Year;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Numéros uniques et lisibles, tirés de séquences PostgreSQL : F-2026-000123, R-2026-000045. */
@Component
class Numerotation {

    private final JdbcTemplate jdbc;
    private final Clock horloge;

    Numerotation(JdbcTemplate jdbc, Clock horloge) {
        this.jdbc = jdbc;
        this.horloge = horloge;
    }

    String facture() {
        return format("F", "seq_facture");
    }

    String recu() {
        return format("R", "seq_recu");
    }

    private String format(String prefixe, String sequence) {
        Long n = jdbc.queryForObject("select nextval('" + sequence + "')", Long.class);
        return "%s-%d-%06d".formatted(prefixe, Year.now(horloge).getValue(), n);
    }
}
