CREATE TABLE departements (
                              id_departement BIGSERIAL PRIMARY KEY,
                              departement_name VARCHAR(255) NOT NULL UNIQUE,
                              actif BOOLEAN NOT NULL DEFAULT true
);