CREATE TABLE users (
                       id_user BIGSERIAL PRIMARY KEY,
                       email VARCHAR(150) NOT NULL UNIQUE,
                       password_hash VARCHAR(255) NOT NULL,
                       role_user VARCHAR(20) NOT NULL,
                       actif BOOLEAN NOT NULL DEFAULT TRUE,
                       creation_date TIMESTAMP NOT NULL
);