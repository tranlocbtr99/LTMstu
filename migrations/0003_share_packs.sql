CREATE TABLE IF NOT EXISTS shared_packs (
  code TEXT PRIMARY KEY,
  course_name TEXT NOT NULL,
  pack_json TEXT NOT NULL,
  created_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_shared_packs_created ON shared_packs(created_at DESC);
