CREATE TABLE IF NOT EXISTS courses (
  id TEXT PRIMARY KEY,
  code TEXT NOT NULL,
  name TEXT NOT NULL,
  credits INTEGER NOT NULL DEFAULT 3,
  lecturer TEXT DEFAULT '',
  room TEXT DEFAULT '',
  color TEXT DEFAULT '#C2412D',
  grade_10 REAL,
  exam_date TEXT,
  created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS lessons (
  id TEXT PRIMARY KEY,
  course_id TEXT NOT NULL,
  title TEXT NOT NULL,
  recorded_at TEXT NOT NULL DEFAULT (datetime('now')),
  duration_sec INTEGER DEFAULT 0,
  audio_key TEXT,
  mode TEXT DEFAULT 'speakers',
  transcript TEXT DEFAULT '',
  structured_note_json TEXT DEFAULT '{}',
  exam_focus_markers_json TEXT DEFAULT '[]',
  FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS schedule_slots (
  id TEXT PRIMARY KEY,
  course_id TEXT,
  course_name TEXT NOT NULL,
  day_of_week INTEGER NOT NULL,
  start_time TEXT NOT NULL,
  end_time TEXT NOT NULL,
  room TEXT DEFAULT '',
  lecturer TEXT DEFAULT ''
);

CREATE TABLE IF NOT EXISTS exam_packs (
  id TEXT PRIMARY KEY,
  course_id TEXT NOT NULL,
  title TEXT NOT NULL,
  pack_json TEXT NOT NULL,
  created_at TEXT NOT NULL DEFAULT (datetime('now')),
  FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_lessons_course ON lessons(course_id);
CREATE INDEX IF NOT EXISTS idx_exam_packs_course ON exam_packs(course_id);
