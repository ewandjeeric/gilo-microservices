-- Devise du loyer copiée du service Logements (XAF pour les logements déjà copiés).
alter table logement_copie add column if not exists devise varchar(3) not null default 'XAF';
