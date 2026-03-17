CREATE TABLE dealers (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    subscription_type VARCHAR(10) CHECK (subscription_type IN ('BASIC', 'PREMIUM')) NOT NULL
);

CREATE TABLE vehicles (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    dealer_id UUID NOT NULL,
    model VARCHAR(255) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    status VARCHAR(10) CHECK (status IN ('AVAILABLE', 'SOLD')) NOT NULL,
    FOREIGN KEY (dealer_id) REFERENCES dealers(id)
);