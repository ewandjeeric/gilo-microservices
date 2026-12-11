-- Compte bloqué après 5 mots de passe faux, jusqu'à la réinitialisation du mot de passe.
alter table utilisateur add column if not exists bloque boolean not null default false;
