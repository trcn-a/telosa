UPDATE tasks AS task
SET due_date = dates.new_due
FROM (VALUES
    ('d88abda8-9363-5dfa-8798-b89ec2df438c'::uuid, DATE '2026-12-04', DATE '2026-12-11'),
    ('ac02a314-8a2c-5fe7-a27d-5f4d17704338', DATE '2026-12-02', DATE '2026-12-09'),
    ('e360b920-2933-5dc3-b100-32e82d82f805', DATE '2026-12-03', DATE '2026-12-12'),
    ('a1008e20-0ed2-5a2b-be03-44c663f0beb8', DATE '2026-12-05', DATE '2026-12-18'),
    ('3e9f9924-c309-58ce-a670-cd6c10f901b8', DATE '2026-12-09', DATE '2026-12-16'),
    ('298e3f86-9e20-5557-a72b-e155db1f3c9b', DATE '2026-12-08', DATE '2026-12-15'),
    ('c2e78918-7798-5849-a888-50240aac4cce', DATE '2026-12-10', DATE '2026-12-19'),
    ('f7b63db3-70c8-5906-8dce-b8624861bfde', DATE '2026-12-12', DATE '2026-12-18')
) AS dates(id, old_due, new_due)
WHERE task.id = dates.id AND task.due_date = dates.old_due AND task.status <> 'DONE';

UPDATE learning_goals AS goal
SET due_date = dates.new_due
FROM (VALUES
    ('8801cdba-fc04-53bd-8709-947b1bd9862f'::uuid, DATE '2026-12-05', DATE '2026-12-18'),
    ('a018cb77-1ae7-5afc-a435-ad42af83d0e2', DATE '2026-12-12', DATE '2026-12-18')
) AS dates(id, old_due, new_due)
WHERE goal.id = dates.id AND goal.due_date = dates.old_due;

UPDATE planning_settings
SET horizon_days = 21, fingerprint = NULL
WHERE user_id = 'b3a37776-9e8b-5113-8d60-b031a12f49c6' AND horizon_days = 14;
