-- Версія правил винагород більше не зберігається: журнал фіксує вид, бали, підставу та дату нарахування.
ALTER TABLE completion_rewards DROP COLUMN rules_version;
