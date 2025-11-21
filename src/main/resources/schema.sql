-- H2 Schema initialization for In-Memory Cache POC
-- This script is executed by Spring Data SQL at startup (spring.sql.init.mode=always)
-- It creates the ITEMS table if it doesn't exist

CREATE TABLE IF NOT EXISTS items (
    id BIGINT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    value VARCHAR(255),
    created_at TIMESTAMP NOT NULL
);

-- Create index on created_at for potential query optimization
CREATE INDEX IF NOT EXISTS idx_items_created_at ON items(created_at);

-- Create index on name for potential query optimization
CREATE INDEX IF NOT EXISTS idx_items_name ON items(name);

