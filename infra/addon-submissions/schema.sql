PRAGMA foreign_keys = ON;
CREATE TABLE IF NOT EXISTS creators (
  id TEXT PRIMARY KEY,
  username TEXT NOT NULL UNIQUE,
  display_name TEXT NOT NULL,
  role TEXT NOT NULL DEFAULT 'creator' CHECK(role IN ('creator','admin')),
  password_hash TEXT,
  salt TEXT,
  recovery_hash TEXT,
  created INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS creator_sessions (
  token_hash TEXT PRIMARY KEY,
  user_id TEXT NOT NULL REFERENCES creators(id),
  created INTEGER NOT NULL,
  expires INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS creator_sessions_user ON creator_sessions(user_id);
CREATE INDEX IF NOT EXISTS creator_sessions_expiry ON creator_sessions(expires);
CREATE TABLE IF NOT EXISTS owner_login_links (
  token_hash TEXT PRIMARY KEY,
  expires INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS community_projects (
  id TEXT PRIMARY KEY,
  owner_id TEXT NOT NULL REFERENCES creators(id),
  created INTEGER NOT NULL,
  withdrawn INTEGER NOT NULL DEFAULT 0 CHECK(withdrawn IN (0,1)),
  reason TEXT NOT NULL DEFAULT ''
);
CREATE INDEX IF NOT EXISTS community_projects_owner ON community_projects(owner_id);
CREATE TABLE IF NOT EXISTS community_releases (
  id TEXT PRIMARY KEY,
  project_id TEXT NOT NULL REFERENCES community_projects(id),
  owner_id TEXT NOT NULL REFERENCES creators(id),
  version TEXT NOT NULL,
  status TEXT NOT NULL CHECK(status IN ('pending','approved','rejected','withdrawn','cancelled')),
  payload TEXT NOT NULL,
  reason TEXT NOT NULL DEFAULT '',
  created INTEGER NOT NULL,
  approved_at INTEGER
);
CREATE TRIGGER IF NOT EXISTS community_release_immutable_version BEFORE INSERT ON community_releases
WHEN EXISTS (
  SELECT 1 FROM community_releases r
  JOIN json_each(r.payload, '$.minecraft') old_target
  JOIN json_each(NEW.payload, '$.minecraft') new_target ON old_target.value=new_target.value
  WHERE r.project_id=NEW.project_id AND r.version=NEW.version AND (r.approved_at IS NOT NULL OR r.status='pending')
)
BEGIN SELECT RAISE(ABORT, 'version overlap'); END;
CREATE INDEX IF NOT EXISTS community_release_status ON community_releases(status, created);
CREATE INDEX IF NOT EXISTS community_release_project ON community_releases(project_id, approved_at);
CREATE INDEX IF NOT EXISTS community_release_owner ON community_releases(owner_id, created);
CREATE TABLE IF NOT EXISTS community_reviews (
  id TEXT PRIMARY KEY,
  release_id TEXT NOT NULL,
  actor_id TEXT NOT NULL,
  action TEXT NOT NULL,
  reason TEXT NOT NULL,
  created INTEGER NOT NULL
);
