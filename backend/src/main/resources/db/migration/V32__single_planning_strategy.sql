-- Залишено одну стратегію планування: за найменшим запасом часу. Вибір стратегії більше не зберігається.
ALTER TABLE planning_settings DROP CONSTRAINT IF EXISTS planning_strategy_check;
ALTER TABLE planning_settings DROP COLUMN IF EXISTS strategy;
