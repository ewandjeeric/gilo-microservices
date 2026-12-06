-- Base du service Notifications. Idempotent (if not exists).

-- =====================================================================
-- notifications
-- =====================================================================
create table if not exists notification (
    id               uuid primary key,
    destinataire_id  uuid,
    contact          varchar(512),
    canal            varchar(10)   not null,
    type             varchar(40)   not null,
    titre            varchar(120)  not null,
    message          varchar(1000) not null,
    lien             varchar(80),
    sensible         boolean       not null default false,
    statut           varchar(12)   not null,
    tentatives       int           not null default 0,
    derniere_erreur  varchar(255),
    lue              boolean       not null default false,
    cree_le          timestamptz   not null,
    envoyee_le       timestamptz
);
create index if not exists ix_notification_centre on notification (destinataire_id, cree_le desc) where canal = 'IN_APP';
create index if not exists ix_notification_echecs on notification (cree_le) where statut = 'ECHEC';

create table if not exists appareil (
    id              uuid primary key,
    utilisateur_id  uuid         not null,
    jeton_push      varchar(512) not null unique,
    plateforme      varchar(10)  not null,
    mis_a_jour_le   timestamptz  not null
);
create index if not exists ix_appareil_utilisateur on appareil (utilisateur_id);

-- Copies locales : contacts des utilisateurs, noms et gestionnaires des logements
create table if not exists contact_copie (
    id         uuid primary key,
    prenom     varchar(80),
    nom        varchar(80),
    telephone  varchar(20),
    email      varchar(160),
    langue     varchar(5)
);

create table if not exists logement_copie (
    id           uuid primary key,
    bailleur_id  uuid not null,
    nom          varchar(120)
);

create table if not exists collaborateur_copie (
    id                uuid primary key,
    collaboration_id  uuid not null,
    logement_id       uuid not null,
    collaborateur_id  uuid not null
);
create index if not exists ix_collaborateur_copie on collaborateur_copie (logement_id);
create index if not exists ix_collaborateur_copie_collab on collaborateur_copie (collaboration_id);
