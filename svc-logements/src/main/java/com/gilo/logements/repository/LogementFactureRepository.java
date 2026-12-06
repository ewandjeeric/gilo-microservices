package com.gilo.logements.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.logements.entite.LogementFacture;

public interface LogementFactureRepository extends JpaRepository<LogementFacture, UUID> {
}
