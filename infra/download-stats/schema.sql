CREATE TABLE IF NOT EXISTS download_counts (
  day TEXT NOT NULL,
  version TEXT NOT NULL,
  downloads INTEGER NOT NULL DEFAULT 0 CHECK (downloads >= 0),
  PRIMARY KEY (day, version)
) WITHOUT ROWID;
