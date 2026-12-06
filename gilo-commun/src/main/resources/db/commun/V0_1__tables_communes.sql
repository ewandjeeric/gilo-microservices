-- Tables techniques présentes dans la base de chaque micro-service (fournies par gilo-commun).
-- Idempotent : rien n'est recréé si la table existe déjà.

-- Événements à publier (motif outbox)
create table if not exists evenement_sortant (
    id               uuid primary key,
    type             varchar(60)  not null,
    cle_routage      varchar(100) not null,
    contenu          text         not null,
    correlation      varchar(64),
    cree_le          timestamptz  not null,
    publie_le        timestamptz,
    tentatives       int          not null default 0,
    derniere_erreur  varchar(255)
);
create index if not exists ix_evenement_sortant_attente on evenement_sortant (cree_le) where publie_le is null;

-- Événements reçus déjà traités (idempotence)
create table if not exists evenement_traite (
    id         uuid primary key,
    type       varchar(60) not null,
    traite_le  timestamptz not null
);
create index if not exists ix_evenement_traite_date on evenement_traite (traite_le);

-- Journal des actions sensibles du service, consolidé par svc-administration en phase 2
create table if not exists journal_activite (
    id          uuid primary key,
    acteur      uuid,
    action      varchar(60)  not null,
    objet       varchar(120) not null,
    detail      varchar(500),
    horodatage  timestamptz  not null
);
create index if not exists ix_journal_acteur on journal_activite (acteur, horodatage desc);
create index if not exists ix_journal_objet  on journal_activite (objet);
