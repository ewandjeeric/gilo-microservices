-- Pays choisi à l'inscription (code ISO 3166-1 alpha-2), qui détermine l'indicatif du téléphone.
alter table utilisateur add column if not exists pays varchar(2) not null default 'CM';
