CREATE TABLE revoked_tokens (
                                id BIGSERIAL PRIMARY KEY,
                                jti VARCHAR(36) NOT NULL UNIQUE,
                                expiry_date TIMESTAMP NOT NULL,
                                revoked_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_revoked_tokens_jti ON revoked_tokens(jti);