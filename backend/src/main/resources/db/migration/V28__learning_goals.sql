-- Навчальні цілі. Ціль належить дисципліні; основне завдання може входити в одну ціль або існувати самостійно.
-- Підзавдання пов'язуються з ціллю лише через батьківське завдання, тому goal_id заповнюється тільки в основних завдань.
-- Прогрес і досягнення цілі не зберігаються: вони обчислюються зі статусів основних завдань.
CREATE TABLE learning_goals (
    id UUID PRIMARY KEY,
    subject_id UUID NOT NULL REFERENCES subjects(id),
    title VARCHAR(200) NOT NULL,
    description VARCHAR(5000) NOT NULL DEFAULT '',
    due_date DATE,
    archived_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_goal_subject UNIQUE (id, subject_id),
    CONSTRAINT chk_goal_title CHECK (length(btrim(title)) > 0)
);
CREATE INDEX idx_goals_subject ON learning_goals(subject_id);

ALTER TABLE tasks ADD COLUMN goal_id UUID;
-- Завдання й ціль мають належати одній дисципліні; MATCH SIMPLE пропускає завдання без цілі.
ALTER TABLE tasks ADD CONSTRAINT fk_task_goal_subject FOREIGN KEY (goal_id, subject_id) REFERENCES learning_goals(id, subject_id);
ALTER TABLE tasks ADD CONSTRAINT chk_goal_main_task CHECK (goal_id IS NULL OR parent_task_id IS NULL);
CREATE INDEX idx_tasks_goal ON tasks(goal_id);
