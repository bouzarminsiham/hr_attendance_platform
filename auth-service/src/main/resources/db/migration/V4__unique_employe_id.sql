-- Un employé ne peut être lié qu'à un seul compte (plusieurs NULL restent autorisés)
CREATE UNIQUE INDEX uq_users_employe_id ON users(employe_id);
