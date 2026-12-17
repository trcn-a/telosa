-- Винесення з таблиці tasks двох груп полів в окремі таблиці зі зв'язком один до одного:
--   task_prediction_snapshots — початкові характеристики завдання, на яких навчається модель прогнозування;
--   task_classroom_sources    — походження та зовнішній стан завдань, імпортованих із Google Classroom.
-- Номер міграції більший за демонстраційні міграції (db/demo, V1000–V1008), які ще заповнюють ці поля
-- безпосередньо в tasks; так вони виконуються до розділення і їх не потрібно змінювати.

CREATE TABLE task_prediction_snapshots (
    task_id UUID PRIMARY KEY REFERENCES tasks(id) ON DELETE CASCADE,
    prediction_snapshot BOOLEAN NOT NULL DEFAULT TRUE,
    initial_estimated_minutes INTEGER,
    initial_priority VARCHAR(10),
    initial_task_type VARCHAR(24),
    initial_difficulty VARCHAR(10),
    characteristics_captured_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT chk_snapshot_estimate CHECK (initial_estimated_minutes > 0),
    CONSTRAINT chk_snapshot_priority CHECK (initial_priority IN ('LOW','MEDIUM','HIGH')),
    CONSTRAINT chk_snapshot_task_type CHECK (initial_task_type IN ('LABORATORY','PRACTICE','NOTES','EXAM_PREPARATION','OTHER')),
    CONSTRAINT chk_snapshot_difficulty CHECK (initial_difficulty IN ('LOW','MEDIUM','HIGH'))
);

-- Рядок створюється лише для завдань, у яких є хоча б одне зафіксоване значення.
INSERT INTO task_prediction_snapshots(task_id, prediction_snapshot, initial_estimated_minutes, initial_priority,
                                      initial_task_type, initial_difficulty, characteristics_captured_at)
SELECT id, prediction_snapshot, initial_estimated_minutes, initial_priority,
       initial_task_type, initial_difficulty, characteristics_captured_at
FROM tasks
WHERE prediction_snapshot
   OR characteristics_captured_at IS NOT NULL
   OR initial_estimated_minutes IS NOT NULL
   OR initial_priority IS NOT NULL
   OR initial_task_type IS NOT NULL
   OR initial_difficulty IS NOT NULL;

CREATE TABLE task_classroom_sources (
    task_id UUID PRIMARY KEY REFERENCES tasks(id) ON DELETE CASCADE,
    classroom_course_id UUID NOT NULL REFERENCES classroom_courses(id),
    external_id VARCHAR(100) NOT NULL,
    external_url VARCHAR(1000),
    external_state VARCHAR(30),
    -- Стан здачі в Classroom зберігається окремо від локального статусу завдання.
    submission_state VARCHAR(30),
    source_available BOOLEAN NOT NULL DEFAULT TRUE,
    external_synced_at TIMESTAMP WITH TIME ZONE,
    -- Зовнішній ідентифікатор запобігає дублікатам при повторній синхронізації.
    CONSTRAINT uq_task_classroom_external UNIQUE (classroom_course_id, external_id)
);

INSERT INTO task_classroom_sources(task_id, classroom_course_id, external_id, external_url, external_state,
                                   submission_state, source_available, external_synced_at)
SELECT id, classroom_course_id, external_id, external_url, external_state,
       submission_state, source_available, external_synced_at
FROM tasks
WHERE source = 'CLASSROOM';

ALTER TABLE tasks DROP CONSTRAINT chk_task_source_ids;
DROP INDEX uq_task_external;

ALTER TABLE tasks
    DROP COLUMN prediction_snapshot,
    DROP COLUMN initial_estimated_minutes,
    DROP COLUMN initial_priority,
    DROP COLUMN initial_task_type,
    DROP COLUMN initial_difficulty,
    DROP COLUMN characteristics_captured_at,
    DROP COLUMN classroom_course_id,
    DROP COLUMN external_id,
    DROP COLUMN external_url,
    DROP COLUMN external_state,
    DROP COLUMN submission_state,
    DROP COLUMN source_available,
    DROP COLUMN external_synced_at;
