package com.gilo.facturation.repository;

import com.gilo.facturation.entite.ParametreFacturation;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametreFacturationRepository extends JpaRepository<ParametreFacturation, UUID> {
}
