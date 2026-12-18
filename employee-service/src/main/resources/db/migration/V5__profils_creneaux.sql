-- Créneau : plage horaire réutilisable (ex. 08:00-12:00)
CREATE TABLE creneaux (
    id_creneau  BIGSERIAL PRIMARY KEY,
    heure_debut TIME NOT NULL,
    heure_fin   TIME NOT NULL,
    CONSTRAINT ck_creneau_ordre CHECK (heure_fin > heure_debut),
    CONSTRAINT uq_creneau UNIQUE (heure_debut, heure_fin)
);

-- Profil : combinaison de créneaux + jours travaillés
CREATE TABLE profils (
    id_profil BIGSERIAL PRIMARY KEY,
    nom       VARCHAR(100) NOT NULL
);
CREATE UNIQUE INDEX uq_profils_nom_lower ON profils (LOWER(nom));

CREATE TABLE profil_jours (
    profil_id BIGINT      NOT NULL REFERENCES profils(id_profil),
    jour      VARCHAR(10) NOT NULL,
    PRIMARY KEY (profil_id, jour)
);

CREATE TABLE profil_creneaux (
    profil_id  BIGINT NOT NULL REFERENCES profils(id_profil),
    creneau_id BIGINT NOT NULL REFERENCES creneaux(id_creneau),
    PRIMARY KEY (profil_id, creneau_id)
);

-- Un employé a un profil horaire
ALTER TABLE employes ADD COLUMN profil_id BIGINT REFERENCES profils(id_profil);
