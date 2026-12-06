package com.gilo.utilisateurs.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.utilisateurs.entite.LogementConnu;

public interface LogementConnuRepository extends JpaRepository<LogementConnu, UUID> {
}
