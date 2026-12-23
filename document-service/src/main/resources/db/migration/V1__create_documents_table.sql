CREATE TABLE documents (
    id_document            BIGSERIAL PRIMARY KEY,
    nom_fichier            VARCHAR(255) NOT NULL,   -- nom d'origine, pour l'affichage
    type_document          VARCHAR(30)  NOT NULL,   -- CONTRAT, CIN, DIPLOME, ATTESTATION, CERTIFICAT_MEDICAL, FICHE_DE_PAIE
    chemin_stockage        VARCHAR(255) NOT NULL UNIQUE, -- nom UUID du fichier sur disque
    content_type           VARCHAR(100) NOT NULL,
    taille_octets          BIGINT       NOT NULL,
    employe_id             BIGINT       NOT NULL,   -- référence applicative vers employee-service (pas de FK SQL)
    date_depot             TIMESTAMP    NOT NULL DEFAULT now(),
    supprime_logiquement   BOOLEAN      NOT NULL DEFAULT false
);

CREATE INDEX idx_documents_employe ON documents (employe_id) WHERE supprime_logiquement = false;
