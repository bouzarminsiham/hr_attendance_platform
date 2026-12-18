CREATE TABLE employes (
                           id_employe BIGSERIAL PRIMARY KEY,
                           matricule VARCHAR(255) NOT NULL UNIQUE,
                           last_name VARCHAR(255),
                           first_name VARCHAR(255),
                           birth_date DATE,
                           cin VARCHAR(255) NOT NULL UNIQUE,
                           date_embauche DATE,
                           actif BOOLEAN NOT NULL DEFAULT true,
                           departement_id BIGINT REFERENCES departements(id_departement),
                           poste_id BIGINT REFERENCES postes(id_poste),
                           manager_id BIGINT REFERENCES employes(id_employe)
);