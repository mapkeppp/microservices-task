-- Base table: see init-scripts/resource-db. Statements below are idempotent and run on every start.
CREATE TABLE IF NOT EXISTS resources (
    id SERIAL PRIMARY KEY,
    s3_key VARCHAR(255)
);

ALTER TABLE resources ADD COLUMN IF NOT EXISTS state VARCHAR(20);
ALTER TABLE resources ADD COLUMN IF NOT EXISTS bucket VARCHAR(255);
ALTER TABLE resources ADD COLUMN IF NOT EXISTS path VARCHAR(255);

-- Files uploaded before module 6 were all permanent and lived in the root of the old bucket.
UPDATE resources SET state = 'PERMANENT', bucket = 'resources-bucket', path = '/' WHERE bucket IS NULL;

-- Stub copy of storage entries, used by the circuit breaker fallback when storage-service is down.
CREATE TABLE IF NOT EXISTS storage_stubs (
    id INTEGER PRIMARY KEY,
    storage_type VARCHAR(20) NOT NULL UNIQUE,
    bucket VARCHAR(255) NOT NULL,
    path VARCHAR(255) NOT NULL
);

INSERT INTO storage_stubs (id, storage_type, bucket, path) VALUES
    (1, 'STAGING', 'staging-bucket', '/files'),
    (2, 'PERMANENT', 'permanent-bucket', '/files')
ON CONFLICT DO NOTHING;
