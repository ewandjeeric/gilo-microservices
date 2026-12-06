-- Base du service Facturation et paiements. Idempotent (if not exists).

-- =====================================================================
-- facturation (montants en francs CFA entiers)
-- =====================================================================
create sequence if not exists seq_facture;
create sequence if not exists seq_recu;

create table if not exists facture (
    id                 uuid primary key,
    version            bigint       not null default 0,
    numero             varchar(20)  not null unique,
    logement_id        uuid         not null,
    location_id        uuid,
    locataire_id       uuid,
    destinataire       varchar(120) not null,
    periode_debut      date         not null,
    mois_par_periode   int          not null,
    periode_libelle    varchar(80)  not null,
    date_emission      date         not null,
    date_echeance      date         not null,
    montant_du         bigint       not null check (montant_du > 0),
    montant_paye       bigint       not null default 0,
    statut             varchar(25)  not null,
    anticipee          boolean      not null default false,
    soldee_le          date,
    motif_annulation   varchar(500),
    annulee_par        uuid,
    annulee_le         timestamptz,
    constraint ck_facture_paye check (montant_paye between 0 and montant_du)
);
-- Une seule facture valide par logement et par période
create unique index if not exists ux_facture_periode on facture (logement_id, periode_debut) where statut <> 'ANNULEE';
create index if not exists ix_facture_logement on facture (logement_id, statut);
create index if not exists ix_facture_location on facture (location_id);
create index if not exists ix_facture_ouvertes on facture (date_echeance) where statut in ('EMISE', 'PARTIELLEMENT_PAYEE', 'EN_RETARD');

create table if not exists paiement (
    id                uuid primary key,
    logement_id       uuid         not null,
    location_id       uuid,
    locataire_id      uuid,
    montant           bigint       not null check (montant > 0),
    date_paiement     date         not null,
    moyen             varchar(20)  not null,
    statut            varchar(15)  not null,
    nom_payeur        varchar(120),
    note              varchar(500),
    enregistre_par    uuid         not null,
    enregistre_le     timestamptz  not null,
    numero_recu       varchar(20)  not null unique,
    motif_annulation  varchar(500),
    annule_par        uuid,
    annule_le         timestamptz
);
create index if not exists ix_paiement_logement on paiement (logement_id, enregistre_le desc);
create index if not exists ix_paiement_location on paiement (location_id);

create table if not exists affectation_paiement (
    id               uuid primary key,
    paiement_id      uuid        not null references paiement (id),
    facture_id       uuid        not null references facture (id),
    numero_facture   varchar(20) not null,
    periode_libelle  varchar(80) not null,
    montant          bigint      not null check (montant > 0),
    rang             int         not null
);
create index if not exists ix_affectation_facture on affectation_paiement (facture_id);
create index if not exists ix_affectation_paiement on affectation_paiement (paiement_id);

create table if not exists parametre_facturation (
    logement_id             uuid primary key,
    jours_emission_avant    int     not null,
    jours_rappel_avant      int     not null,
    rappel_jour_meme        boolean not null,
    jours_premiere_relance  int     not null,
    intervalle_relance      int     not null
);

create table if not exists alerte_envoyee (
    id          uuid primary key,
    facture_id  uuid        not null references facture (id),
    type        varchar(20) not null,
    jour        date        not null,
    constraint ux_alerte unique (facture_id, type, jour)
);


-- Copies locales alimentées par les événements des services Logements et Utilisateurs
create table if not exists logement_copie (
    id                uuid primary key,
    bailleur_id       uuid         not null,
    nom               varchar(120),
    ville             varchar(80),
    quartier          varchar(80),
    loyer             bigint       not null,
    periodicite       varchar(20)  not null,
    mois_par_periode  int          not null,
    jour_echeance     int          not null,
    actif             boolean      not null,
    occupe            boolean      not null
);
create index if not exists ix_logement_copie_occupe on logement_copie (id) where actif and occupe;

create table if not exists location_copie (
    id                  uuid primary key,
    logement_id         uuid         not null,
    locataire_id        uuid,
    nom_occupant        varchar(120) not null,
    telephone_occupant  varchar(20),
    debut               date         not null,
    fin                 date
);
create index if not exists ix_location_copie_logement on location_copie (logement_id) where fin is null;
create index if not exists ix_location_copie_locataire on location_copie (locataire_id);

create table if not exists collaborateur_copie (
    id                uuid primary key,
    collaboration_id  uuid not null,
    logement_id       uuid not null,
    collaborateur_id  uuid not null
);
create index if not exists ix_collaborateur_copie on collaborateur_copie (logement_id, collaborateur_id);
create index if not exists ix_collaborateur_copie_collab on collaborateur_copie (collaboration_id);

create table if not exists contact_copie (
    id         uuid primary key,
    prenom     varchar(80),
    nom        varchar(80),
    telephone  varchar(20),
    email      varchar(160),
    langue     varchar(5)
);
