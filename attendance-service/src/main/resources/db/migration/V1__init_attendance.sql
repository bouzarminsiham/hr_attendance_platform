-- Schéma initial d'attendance_db. Les profils et créneaux appartiennent à employee-service :
-- ici on ne garde que leurs identifiants (pas de clé étrangère entre bases).

CREATE TABLE pointages (
    id_pointage              BIGSERIAL    PRIMARY KEY,
    employe_id               BIGINT       NOT NULL,
    manager_id               BIGINT,
    date_pointage            DATE         NOT NULL,
    creneau_id               BIGINT       NOT NULL,
    creneau_debut            TIME         NOT NULL,
    creneau_fin              TIME         NOT NULL,
    heure_arrivee            TIME,
    heure_depart             TIME,
    duree_retard             NUMERIC(21,0),
    status                   VARCHAR(20)  NOT NULL DEFAULT 'ABSENT',
    duree_travaillee         NUMERIC(21,0),
    duree_heures_sup         NUMERIC(21,0),
    statut_heures_sup        VARCHAR(20)  NOT NULL DEFAULT 'NON_APPLICABLE',
    duree_heures_sup_majoree NUMERIC(21,0),
    motif_refus_heures_sup   VARCHAR(255),
    CONSTRAINT uq_pointage_jour_creneau UNIQUE (employe_id, date_pointage, creneau_id)
);
CREATE INDEX idx_pointages_employe_date ON pointages (employe_id, date_pointage);
CREATE INDEX idx_pointages_hs_manager ON pointages (statut_heures_sup, manager_id);

CREATE TABLE jours_cloture (
    id_jour_cloture             BIGSERIAL   PRIMARY KEY,
    employe_id                  BIGINT      NOT NULL,
    date_jour                   DATE        NOT NULL,
    statut                      VARCHAR(30) NOT NULL,
    duree_travaillee            NUMERIC(21,0),
    duree_heures_sup            NUMERIC(21,0),
    duree_manquante             NUMERIC(21,0),
    duree_heures_sup_en_attente NUMERIC(21,0),
    pointage_id                 BIGINT,
    demande_absence_id          BIGINT,
    date_calcul                 TIMESTAMP   NOT NULL,
    CONSTRAINT uq_jour_cloture UNIQUE (employe_id, date_jour)
);

CREATE TABLE demandes_correction (
    id_correction          BIGSERIAL    PRIMARY KEY,
    employe_id             BIGINT       NOT NULL,
    manager_id             BIGINT,
    date_concernee         DATE         NOT NULL,
    creneau_id             BIGINT       NOT NULL,
    heure_arrivee_proposee TIME,
    heure_depart_proposee  TIME,
    motif                  VARCHAR(500) NOT NULL,
    statut                 VARCHAR(20)  NOT NULL DEFAULT 'EN_ATTENTE',
    motif_refus            VARCHAR(500),
    date_creation          TIMESTAMP    NOT NULL
);
CREATE INDEX idx_corrections_employe ON demandes_correction (employe_id, date_concernee);
CREATE INDEX idx_corrections_statut_manager ON demandes_correction (statut, manager_id);

CREATE TABLE jours_feries (
    id_jour_ferie BIGSERIAL PRIMARY KEY,
    date          DATE         NOT NULL UNIQUE,
    libelle       VARCHAR(255) NOT NULL
);

CREATE TABLE sessions_qr (
    jeton           VARCHAR(36) PRIMARY KEY,
    date_expiration TIMESTAMP   NOT NULL,
    utilise         BOOLEAN     NOT NULL DEFAULT FALSE
);
CREATE INDEX idx_sessions_qr_expiration ON sessions_qr (date_expiration);

-- Copie locale des absences validées dans leave-service (id = id de la demande là-bas)
CREATE TABLE absences_validees (
    demande_id BIGINT      PRIMARY KEY,
    employe_id BIGINT      NOT NULL,
    date_debut DATE        NOT NULL,
    date_fin   DATE        NOT NULL,
    type       VARCHAR(30) NOT NULL,
    valorisee  BOOLEAN     NOT NULL,
    annulee    BOOLEAN     NOT NULL DEFAULT FALSE,
    date_maj   TIMESTAMP   NOT NULL
);
CREATE INDEX idx_absences_employe ON absences_validees (employe_id, date_debut, date_fin);
