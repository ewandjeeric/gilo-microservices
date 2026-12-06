-- Base du service Logements. Idempotent (if not exists).

create table if not exists logement (
    id             uuid primary key,
    version        bigint       not null default 0,
    bailleur_id    uuid         not null,
    nom            varchar(120) not null,
    ville          varchar(80)  not null,
    quartier       varchar(80)  not null,
    type           varchar(20)  not null,
    loyer          bigint       not null check (loyer > 0),
    periodicite    varchar(20)  not null,
    jour_echeance  int          not null check (jour_echeance between 1 and 31),
    occupation     varchar(10)  not null default 'LIBRE',
    est_public     boolean      not null default false,
    actif          boolean      not null default true,
    jeton_partage  varchar(64)  not null unique,
    cree_le        timestamptz  not null
);
create index if not exists ix_logement_bailleur on logement (bailleur_id, cree_le desc);
create index if not exists ix_logement_recherche on logement (ville, quartier) where est_public and actif and occupation = 'LIBRE';

create table if not exists photo_logement (
    id           uuid primary key,
    logement_id  uuid         not null references logement (id) on delete cascade,
    chemin       varchar(255) not null,
    ordre        int          not null
);
create index if not exists ix_photo_logement on photo_logement (logement_id, ordre);

create table if not exists location (
    id                  uuid primary key,
    logement_id         uuid         not null references logement (id),
    locataire_id        uuid,
    nom_occupant        varchar(120) not null,
    telephone_occupant  varchar(20),
    debut               date         not null,
    fin                 date,
    statut              varchar(10)  not null default 'ACTIVE',
    constraint ck_location_dates check (fin is null or fin >= debut)
);
-- Un seul locataire actif par logement (RG-8)
create unique index if not exists ux_location_active on location (logement_id) where statut = 'ACTIVE';
create index if not exists ix_location_locataire on location (locataire_id) where locataire_id is not null;

-- Copies locales alimentées par les événements des autres services
create table if not exists collaborateur_logement (
    id                uuid primary key,
    collaboration_id  uuid not null,
    logement_id       uuid not null references logement (id) on delete cascade,
    collaborateur_id  uuid not null,
    bailleur_id       uuid not null
);
create index if not exists ix_collab_logement on collaborateur_logement (collaborateur_id, logement_id);
create index if not exists ix_collab_collaboration on collaborateur_logement (collaboration_id);

create table if not exists utilisateur_connu (
    id         uuid primary key,
    prenom     varchar(80),
    nom        varchar(80),
    telephone  varchar(20),
    email      varchar(160)
);
create index if not exists ix_utilisateur_connu_tel on utilisateur_connu (telephone);
create index if not exists ix_utilisateur_connu_email on utilisateur_connu (email);

create table if not exists logement_facture (
    logement_id  uuid primary key,
    depuis       timestamptz not null
);
