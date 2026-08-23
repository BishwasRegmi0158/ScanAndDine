CREATE TABLE restaurant (
                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            name VARCHAR(150) NOT NULL,
                            address VARCHAR(255),
                            status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                            created_at TIMESTAMP NOT NULL DEFAULT now(),
                            updated_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE restaurant_staff (
                                  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  restaurant_id UUID NOT NULL REFERENCES restaurant(id) ON DELETE CASCADE,
                                  name VARCHAR(100) NOT NULL,
                                  email VARCHAR(150) NOT NULL UNIQUE,
                                  password VARCHAR(255) NOT NULL,
                                  role VARCHAR(20) NOT NULL,
                                  created_at TIMESTAMP NOT NULL DEFAULT now(),
                                  updated_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_staff_restaurant_id ON restaurant_staff(restaurant_id);