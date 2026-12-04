CREATE TABLE IF NOT EXISTS storages (
    id SERIAL PRIMARY KEY,
    storage_type VARCHAR(20) NOT NULL,
    bucket VARCHAR(255) NOT NULL,
    path VARCHAR(255) NOT NULL,
    CONSTRAINT uk_storages_bucket_path UNIQUE (bucket, path)
);

-- one storage per type: StorageClient resolves a storage by type, so it must be unambiguous.
-- Unique index (not ALTER TABLE ... ADD CONSTRAINT) so it is also applied to already existing tables.
CREATE UNIQUE INDEX IF NOT EXISTS uk_storages_storage_type ON storages (storage_type);
