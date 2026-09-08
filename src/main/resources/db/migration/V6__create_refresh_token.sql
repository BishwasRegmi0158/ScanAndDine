CREATE TABLE refresh_token (
                               id UUID PRIMARY KEY,
                               token_hash VARCHAR(255) NOT NULL UNIQUE,
                               staff_id UUID NOT NULL REFERENCES restaurant_staff(id) ON DELETE CASCADE,
                               expires_at TIMESTAMP NOT NULL,
                               revoked BOOLEAN NOT NULL DEFAULT FALSE,
                               created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_token_staff_id ON refresh_token(staff_id);