CREATE TABLE demandes_absence (
    id_demande           BIGSERIAL    PRIMARY KEY,
    employe_id           BIGINT       NOT NULL,
    manager_id           BIGINT,
    type                 VARCHAR(30)  NOT NULL,
    date_debut           DATE         NOT NULL,
    date_fin             DATE         NOT NULL,
    motif                VARCHAR(255) NOT NULL,
    statut               VARCHAR(30)  NOT NULL,
    motif_decision       VARCHAR(255),
    decide_par           BIGINT,
    date_creation        TIMESTAMP    NOT NULL,
    validee_le           TIMESTAMP,
    pointage_a_jour      BOOLEAN      NOT NULL DEFAULT TRUE,
    tentatives_sync      INT          NOT NULL DEFAULT 0,
    derniere_erreur_sync VARCHAR(255),
    CONSTRAINT ck_demande_dates CHECK (date_fin >= date_debut)
);

CREATE INDEX idx_demandes_employe ON demandes_absence (employe_id);
CREATE INDEX idx_demandes_manager_statut ON demandes_absence (manager_id, statut);
CREATE INDEX idx_demandes_statut ON demandes_absence (statut);
CREATE INDEX idx_demandes_a_synchroniser ON demandes_absence (pointage_a_jour) WHERE pointage_a_jour = FALSE;
