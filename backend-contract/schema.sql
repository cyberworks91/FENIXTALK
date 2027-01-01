CREATE TABLE IF NOT EXISTS users (
  phone_normalized TEXT PRIMARY KEY,
  phone_raw TEXT NOT NULL,
  username TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  device_id_hash TEXT,
  display_name TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  avatar_key TEXT NOT NULL DEFAULT 'person',
  token_hash TEXT NOT NULL,
  session_version INTEGER NOT NULL DEFAULT 1,
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_users_device_id
  ON users(device_id_hash);

INSERT OR IGNORE INTO users (
  phone_normalized, phone_raw, username, password_hash, device_id_hash,
  display_name, description, avatar_key, token_hash, session_version, created_at, updated_at
) VALUES (
  '+0000000000',
  '+0000000000',
  'admin',
  'pbkdf2$100000$0e725bf08969f7f0f030f3ac440f2f78$add8b3fc8f4b7b87c1069949dbd584c7105d22d022dd4c718b4877e4e2cf1dcd',
  NULL,
  'Admin',
  'Cuenta de prueba FenixTalk',
  'shield',
  'seeded-no-active-token',
  1,
  0,
  0
);

CREATE TABLE IF NOT EXISTS revoked_tokens (
  token_hash TEXT PRIMARY KEY,
  reason TEXT NOT NULL,
  revoked_at INTEGER NOT NULL,
  expires_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_revoked_tokens_expires
  ON revoked_tokens(expires_at);

CREATE TABLE IF NOT EXISTS channels (
  id TEXT PRIMARY KEY,
  code TEXT NOT NULL,
  name TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  icon_key TEXT NOT NULL DEFAULT 'public',
  is_private INTEGER NOT NULL DEFAULT 0,
  is_direct INTEGER NOT NULL DEFAULT 0,
  created_by TEXT NOT NULL,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS channel_members (
  channel_id TEXT NOT NULL,
  phone_normalized TEXT NOT NULL,
  is_admin INTEGER NOT NULL DEFAULT 0,
  joined_at INTEGER NOT NULL,
  PRIMARY KEY (channel_id, phone_normalized),
  FOREIGN KEY (channel_id) REFERENCES channels(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_channel_members_phone
  ON channel_members(phone_normalized);

CREATE TABLE IF NOT EXISTS pending_messages (
  id TEXT PRIMARY KEY,
  channel_id TEXT NOT NULL,
  sender_phone TEXT NOT NULL,
  sender_name TEXT NOT NULL,
  msg_type TEXT NOT NULL,
  text_content TEXT NOT NULL DEFAULT '',
  media_key TEXT,
  media_name TEXT,
  media_mime TEXT,
  media_size INTEGER NOT NULL DEFAULT 0,
  audio_duration_ms INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL,
  expires_at INTEGER NOT NULL,
  FOREIGN KEY (channel_id) REFERENCES channels(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_pending_messages_expires
  ON pending_messages(expires_at);

CREATE TABLE IF NOT EXISTS pending_deliveries (
  message_id TEXT NOT NULL,
  recipient_phone TEXT NOT NULL,
  created_at INTEGER NOT NULL,
  PRIMARY KEY (message_id, recipient_phone),
  FOREIGN KEY (message_id) REFERENCES pending_messages(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_pending_deliveries_recipient
  ON pending_deliveries(recipient_phone);

CREATE TABLE IF NOT EXISTS ephemeral_media (
  media_key TEXT PRIMARY KEY,
  owner_phone TEXT NOT NULL,
  original_name TEXT NOT NULL,
  mime_type TEXT NOT NULL,
  size_bytes INTEGER NOT NULL,
  total_chunks INTEGER NOT NULL,
  created_at INTEGER NOT NULL,
  expires_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_ephemeral_media_expires
  ON ephemeral_media(expires_at);

CREATE TABLE IF NOT EXISTS ephemeral_media_chunks (
  media_key TEXT NOT NULL,
  chunk_index INTEGER NOT NULL,
  chunk_data TEXT NOT NULL,
  PRIMARY KEY (media_key, chunk_index),
  FOREIGN KEY (media_key) REFERENCES ephemeral_media(media_key) ON DELETE CASCADE
);
