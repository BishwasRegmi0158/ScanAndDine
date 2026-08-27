CREATE TABLE verification_token (
                                    id UUID PRIMARY KEY,
                                    token_hash VARCHAR(255) NOT NULL UNIQUE,
                                    type VARCHAR(50) NOT NULL,
                                    staff_id UUID NOT NULL REFERENCES restaurant_staff(id) ON DELETE CASCADE,
                                    expires_at TIMESTAMP NOT NULL,
                                    used BOOLEAN NOT NULL DEFAULT FALSE,
                                    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_verification_token_staff_type ON verification_token(staff_id, type);