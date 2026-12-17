-- Стратегія планування. Типова залишається за дедлайном до отримання результатів експерименту.
ALTER TABLE planning_settings ADD COLUMN strategy VARCHAR(12) NOT NULL DEFAULT 'DEADLINE';
ALTER TABLE planning_settings ADD CONSTRAINT planning_strategy_check CHECK (strategy IN ('DEADLINE','SLACK'));
