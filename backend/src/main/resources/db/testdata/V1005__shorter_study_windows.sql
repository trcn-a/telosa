UPDATE study_availability
SET end_time = CASE WHEN day_of_week = 6 THEN TIME '12:00' ELSE TIME '17:30' END
WHERE user_id = 'b3a37776-9e8b-5113-8d60-b031a12f49c6'
  AND ((day_of_week BETWEEN 1 AND 5 AND start_time = TIME '15:00' AND end_time = TIME '21:00')
    OR (day_of_week = 6 AND start_time = TIME '10:00' AND end_time = TIME '14:00'));

UPDATE planning_settings
SET fingerprint = NULL
WHERE user_id = 'b3a37776-9e8b-5113-8d60-b031a12f49c6';
