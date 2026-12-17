-- Google Classroom (лише читання). Підключення незалежне від google_calendar_connection.
CREATE TABLE classroom_connection (
    user_id UUID PRIMARY KEY REFERENCES app_users(id),
    refresh_token TEXT NOT NULL,
    revision UUID NOT NULL,
    auto_sync BOOLEAN NOT NULL DEFAULT TRUE,
    last_attempt TIMESTAMP WITH TIME ZONE,
    last_sync TIMESTAMP WITH TIME ZONE,
    last_result VARCHAR(500),
    error VARCHAR(300)
);

CREATE TABLE classroom_courses (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_users(id),
    external_id VARCHAR(100) NOT NULL,
    name VARCHAR(300) NOT NULL,
    section VARCHAR(300),
    url VARCHAR(1000),
    selected BOOLEAN NOT NULL DEFAULT FALSE,
    subject_id UUID REFERENCES subjects(id),
    available BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (user_id, external_id),
    CONSTRAINT chk_course_selected_subject CHECK (NOT selected OR subject_id IS NOT NULL)
);
CREATE INDEX idx_classroom_courses_user ON classroom_courses(user_id);

-- Джерельні поля (title, description, due_date) імпортованих завдань оновлюються із Classroom;
-- локальні характеристики, облік часу та прив'язка до цілі не змінюються. Власні нотатки — окреме поле.
ALTER TABLE tasks ADD COLUMN notes VARCHAR(5000) NOT NULL DEFAULT '';
ALTER TABLE tasks ADD COLUMN source VARCHAR(12) NOT NULL DEFAULT 'LOCAL';
ALTER TABLE tasks ADD COLUMN classroom_course_id UUID REFERENCES classroom_courses(id);
ALTER TABLE tasks ADD COLUMN external_id VARCHAR(100);
ALTER TABLE tasks ADD COLUMN external_url VARCHAR(1000);
ALTER TABLE tasks ADD COLUMN external_state VARCHAR(30);
-- Стан здачі в Classroom зберігається окремо від локального статусу.
ALTER TABLE tasks ADD COLUMN submission_state VARCHAR(30);
ALTER TABLE tasks ADD COLUMN source_available BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE tasks ADD COLUMN external_synced_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE tasks ADD CONSTRAINT chk_task_source CHECK (source IN ('LOCAL','CLASSROOM'));
ALTER TABLE tasks ADD CONSTRAINT chk_task_source_ids CHECK (
    (source = 'LOCAL' AND external_id IS NULL AND classroom_course_id IS NULL) OR
    (source = 'CLASSROOM' AND external_id IS NOT NULL AND classroom_course_id IS NOT NULL));
-- Зовнішній ідентифікатор запобігає дублікатам при повторній синхронізації.
CREATE UNIQUE INDEX uq_task_external ON tasks(classroom_course_id, external_id) WHERE external_id IS NOT NULL;

-- Момент фіксації початкових характеристик для прогнозування. Для наявних завдань із знімком це час створення;
-- для старих завдань без знімка значення залишається порожнім: заднім числом його не відновлюють.
ALTER TABLE tasks ADD COLUMN characteristics_captured_at TIMESTAMP WITH TIME ZONE;
UPDATE tasks SET characteristics_captured_at = created_at WHERE prediction_snapshot;

ALTER TABLE notifications DROP CONSTRAINT chk_notification_kind;
ALTER TABLE notifications ADD CONSTRAINT chk_notification_kind CHECK (kind IN ('SESSION','DEADLINE','PLAN','ACHIEVEMENT','SYNC'));
