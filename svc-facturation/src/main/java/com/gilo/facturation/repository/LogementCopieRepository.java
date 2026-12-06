package com.gilo.facturation.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.facturation.entite.LogementCopie;

public interface LogementCopieRepository extends JpaRepository<LogementCopie, UUID> {

    List<LogementCopie> findByActifTrueAndOccupeTrue();
}
