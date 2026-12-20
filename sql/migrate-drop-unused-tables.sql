-- Remove schema-only tables with no application read/write path.
-- Review retained data before applying this migration in a populated database.
DROP TABLE IF EXISTS feikong_resource_lease_file;
DROP TABLE IF EXISTS feikong_outbox_event;