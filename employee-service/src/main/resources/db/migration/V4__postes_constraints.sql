-- Poste : intitulé obligatoire, unique sans distinction de casse, longueurs limitées
ALTER TABLE postes ALTER COLUMN intitule TYPE VARCHAR(100);
ALTER TABLE postes ALTER COLUMN intitule SET NOT NULL;
ALTER TABLE postes ALTER COLUMN description TYPE VARCHAR(255);
CREATE UNIQUE INDEX uq_postes_intitule_lower ON postes (LOWER(intitule));

-- Département : unicité du nom sans distinction de casse
CREATE UNIQUE INDEX uq_departements_nom_lower ON departements (LOWER(departement_name));
