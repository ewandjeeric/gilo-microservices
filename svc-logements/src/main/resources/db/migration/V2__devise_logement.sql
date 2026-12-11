-- Devise du loyer, choisie à la création du logement ; les logements existants sont en FCFA (XAF).
alter table logement add column if not exists devise varchar(3) not null default 'XAF';
