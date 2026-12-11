-- Devise du loyer copiée du service Logements, pour écrire les montants des messages (FCFA si absente).
alter table logement_copie add column if not exists devise varchar(3);
