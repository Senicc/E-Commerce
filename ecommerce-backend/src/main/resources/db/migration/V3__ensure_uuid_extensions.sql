-- Ensure UUID generator functions exist (dev/prod).
-- Some environments may not have these extensions enabled by default.
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

