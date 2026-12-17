-- Журнал винагород: тип, підстава та версія правил. Наявні записи зберігаються як правила версії 1.
ALTER TABLE completion_rewards ADD COLUMN kind VARCHAR(24);
ALTER TABLE completion_rewards ADD COLUMN basis VARCHAR(200);
ALTER TABLE completion_rewards ADD COLUMN rules_version INTEGER NOT NULL DEFAULT 1;
ALTER TABLE completion_rewards ADD COLUMN goal_id UUID;
ALTER TABLE completion_rewards ADD COLUMN parent_task_id UUID;

UPDATE completion_rewards SET
    kind = CASE WHEN points = 5 THEN 'SUBTASK_COMPLETION' ELSE 'TASK_COMPLETION' END,
    basis = 'Завершення завдання (правила версії 1)';
-- Для вже наявних підзавдань відновлюється батьківське завдання (потрібне для ліміту балів на підзавдання).
UPDATE completion_rewards r SET parent_task_id = t.parent_task_id
    FROM tasks t WHERE t.id = r.task_id AND r.kind = 'SUBTASK_COMPLETION';

ALTER TABLE completion_rewards ALTER COLUMN kind SET NOT NULL;
ALTER TABLE completion_rewards ALTER COLUMN kind SET DEFAULT 'TASK_COMPLETION';
ALTER TABLE completion_rewards ALTER COLUMN basis SET NOT NULL;
ALTER TABLE completion_rewards ALTER COLUMN basis SET DEFAULT 'Завершення завдання';
-- Винагорода за ціль не пов'язана із завданням.
ALTER TABLE completion_rewards ALTER COLUMN task_id DROP NOT NULL;
ALTER TABLE completion_rewards DROP CONSTRAINT rewards_with_id_task_id_key;
ALTER TABLE completion_rewards DROP CONSTRAINT rewards_with_id_points_check;
-- 0 балів допускається: запис фіксує, що нагороду вже розглянуто (наприклад, вичерпано денний ліміт), тож вона не повториться.
ALTER TABLE completion_rewards ADD CONSTRAINT chk_reward_points CHECK (points >= 0);
ALTER TABLE completion_rewards ADD CONSTRAINT chk_reward_kind CHECK (kind IN
    ('TASK_COMPLETION','SUBTASK_COMPLETION','ON_TIME_BONUS','GOAL_ACHIEVEMENT','GOAL_ON_TIME_BONUS'));
ALTER TABLE completion_rewards ADD CONSTRAINT chk_reward_subject CHECK (
    (kind IN ('GOAL_ACHIEVEMENT','GOAL_ON_TIME_BONUS') AND goal_id IS NOT NULL AND task_id IS NULL) OR
    (kind NOT IN ('GOAL_ACHIEVEMENT','GOAL_ON_TIME_BONUS') AND task_id IS NOT NULL));
-- Журнал не має зовнішніх ключів на завдання й цілі: нараховане зберігається після їх видалення.
CREATE UNIQUE INDEX uq_reward_task_kind ON completion_rewards(task_id, kind) WHERE task_id IS NOT NULL;
CREATE UNIQUE INDEX uq_reward_goal_kind ON completion_rewards(goal_id, kind) WHERE goal_id IS NOT NULL;
CREATE INDEX idx_reward_parent ON completion_rewards(user_id, parent_task_id) WHERE parent_task_id IS NOT NULL;

ALTER TABLE user_achievements DROP CONSTRAINT user_achievements_achievement_code_check;
ALTER TABLE user_achievements ADD CONSTRAINT user_achievements_achievement_code_check CHECK (achievement_code IN
    ('first','ten','fifty','streak3','streak7','streak30','goal_first','goals_three','goal_on_time'));
