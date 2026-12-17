UPDATE tasks AS task
SET title = example.title, description = '', task_type = 'PRACTICE', initial_task_type = 'PRACTICE'
FROM (VALUES
    ('b2b3b2f2-ac42-539a-a813-89974750e3a6'::uuid,
     'Спроєктувати поділ сервісу бронювання на модулі', 'Практична робота №1'),
    ('dd3feeef-8ec4-5883-a659-904ec559a678',
     'Обґрунтувати спосіб розгортання сервісу', 'Практична робота №2'),
    ('c2e78918-7798-5849-a888-50240aac4cce',
     'Спроєктувати обробку скасування бронювання', 'Практична робота №3')
) AS example(id, previous_title, title)
WHERE task.id = example.id AND task.title = example.previous_title;

UPDATE subjects
SET description = 'Практичні роботи'
WHERE id = 'cde1146e-8d0e-5bc0-b23e-299ed27786f3' AND description = 'Проєкт і доповідь';

-- Keep time already logged and budget only the work still needed for the demo.
UPDATE tasks AS task
SET estimated_minutes = budget.remaining + COALESCE((
        SELECT SUM(session.minutes)
        FROM study_sessions AS session
        WHERE session.task_id = task.id AND session.status = 'COMPLETED'
    ), 0),
    planning_time_source = 'USER_ESTIMATE'
FROM (VALUES
    ('d88abda8-9363-5dfa-8798-b89ec2df438c'::uuid, 60),
    ('ac02a314-8a2c-5fe7-a27d-5f4d17704338', 90),
    ('e360b920-2933-5dc3-b100-32e82d82f805', 45),
    ('a1008e20-0ed2-5a2b-be03-44c663f0beb8', 60),
    ('3e9f9924-c309-58ce-a670-cd6c10f901b8', 75),
    ('298e3f86-9e20-5557-a72b-e155db1f3c9b', 75),
    ('c2e78918-7798-5849-a888-50240aac4cce', 60),
    ('0906fec1-a1f7-5905-affa-815f0d14c671', 45),
    ('c8dd5a55-71d0-5b43-bc5e-47bbc02dd2a4', 45),
    ('59112172-b0ee-5acd-ac06-40463d65439d', 60),
    ('2bced5ea-0a73-540c-b352-863a04b81097', 60)
) AS budget(id, remaining)
WHERE task.id = budget.id
  AND task.status <> 'DONE'
  AND task.planning_time_source = 'PREDICTION';
