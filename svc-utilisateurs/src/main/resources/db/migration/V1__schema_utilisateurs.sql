-- Base du service Utilisateurs et authentification. Idempotent (if not exists).

create table if not exists utilisateur (
    id                     uuid primary key,
    version                bigint       not null default 0,
    prenom                 varchar(80),
    nom                    varchar(80),
    telephone              varchar(20)  unique,
    email                  varchar(160) unique,
    mot_de_passe_hache     varchar(255) not null,
    ville                  varchar(80),
    quartier               varchar(80),
    langue                 varchar(5)   not null default 'fr',
    theme                  varchar(10)  not null default 'CLAIR',
    photo_chemin           varchar(255),
    statut                 varchar(12)  not null default 'EN_ATTENTE',
    echecs_connexion       int          not null default 0,
    verrouille_jusqua      timestamptz,
    mfa_secret_chiffre     varchar(255),
    mfa_active             boolean      not null default false,
    consentement_le        timestamptz,
    mot_de_passe_modifie_le timestamptz,
    derniere_connexion_le  timestamptz,
    cree_le                timestamptz  not null,
    constraint ck_utilisateur_contact check (telephone is not null or email is not null)
);
create index if not exists ix_utilisateur_attente on utilisateur (cree_le) where statut = 'EN_ATTENTE';

create table if not exists utilisateur_role (
    utilisateur_id  uuid        not null references utilisateur (id) on delete cascade,
    role            varchar(20) not null,
    primary key (utilisateur_id, role)
);

create table if not exists code_verification (
    id              uuid primary key,
    type            varchar(25)  not null,
    utilisateur_id  uuid,
    contact         varchar(160) not null,
    code_hache      varchar(100) not null,
    expire_le       timestamptz  not null,
    tentatives      int          not null default 0,
    utilise_le      timestamptz,
    cree_le         timestamptz  not null
);
create index if not exists ix_code_contact on code_verification (contact, cree_le);
create index if not exists ix_code_utilisateur on code_verification (utilisateur_id);

create table if not exists jeton_renouvellement (
    id              uuid primary key,
    utilisateur_id  uuid         not null references utilisateur (id) on delete cascade,
    empreinte       varchar(64)  not null unique,
    famille         uuid         not null,
    appareil        varchar(80),
    avec_mfa        boolean      not null default false,
    cree_le         timestamptz  not null,
    expire_le       timestamptz  not null,
    remplace_le     timestamptz,
    revoque_le      timestamptz
);
create index if not exists ix_jeton_famille on jeton_renouvellement (famille);
create index if not exists ix_jeton_actifs on jeton_renouvellement (utilisateur_id) where revoque_le is null and remplace_le is null;

create table if not exists defi_mfa (
    id              uuid primary key,
    utilisateur_id  uuid        not null references utilisateur (id) on delete cascade,
    appareil        varchar(80),
    expire_le       timestamptz not null,
    tentatives      int         not null default 0
);

create table if not exists code_secours (
    id              uuid primary key,
    utilisateur_id  uuid        not null references utilisateur (id) on delete cascade,
    empreinte       varchar(64) not null,
    utilise_le      timestamptz
);
create index if not exists ix_code_secours on code_secours (utilisateur_id) where utilise_le is null;

create table if not exists collaboration (
    id                uuid primary key,
    bailleur_id       uuid         not null references utilisateur (id),
    collaborateur_id  uuid         references utilisateur (id),
    contact_invite    varchar(160) not null,
    prenom            varchar(80),
    nom               varchar(80),
    fonction          varchar(30)  not null,
    statut            varchar(10)  not null default 'INVITE',
    jeton             varchar(64)  not null unique,
    expire_le         timestamptz  not null,
    cree_le           timestamptz  not null
);
create index if not exists ix_collaboration_bailleur on collaboration (bailleur_id);
create index if not exists ix_collaboration_collaborateur on collaboration (collaborateur_id, statut);

-- Pas de clé étrangère vers les logements : ils appartiennent au service Logements
create table if not exists collaboration_logement (
    collaboration_id  uuid not null references collaboration (id) on delete cascade,
    logement_id       uuid not null,
    primary key (collaboration_id, logement_id)
);
create index if not exists ix_collaboration_logement on collaboration_logement (logement_id);

-- Copie locale (événements du service Logements)
create table if not exists logement_connu (
    id           uuid primary key,
    bailleur_id  uuid         not null,
    nom          varchar(120),
    actif        boolean      not null default true
);
