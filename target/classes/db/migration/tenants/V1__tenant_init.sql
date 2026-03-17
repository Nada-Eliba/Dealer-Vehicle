CREATE TABLE IF NOT EXISTS dealer (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    subscription_type VARCHAR(50)
);

CREATE TABLE IF NOT EXISTS vehicle (
    id UUID PRIMARY KEY,
    dealer_id UUID,
    make VARCHAR(255),
    model VARCHAR(255),
    price NUMERIC,
    status VARCHAR(50),
    CONSTRAINT fk_dealer FOREIGN KEY (dealer_id) REFERENCES dealer(id)
);
