package com.gilo.notifications.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gilo.notifications.entite.LogementCopie;

public interface LogementCopieRepository extends JpaRepository<LogementCopie, UUID> {
}
