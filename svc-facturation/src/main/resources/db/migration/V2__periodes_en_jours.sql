-- Périodicités hebdomadaire et journalière : durée de la période en jours (0 pour une période en mois).
alter table facture add column if not exists jours_par_periode int not null default 0;
