UPDATE tasks AS task
SET title = example.title
FROM (VALUES
    ('Написати лист', 'Написати електронного листа'),
    ('Підготувати усну розповідь', 'Підготувати розповідь про вихідні'),
    ('Пройти тест із граматики', 'Виконати вправи на Past Simple'),
    ('Прочитати текст', 'Прочитати текст і відповісти на запитання')
) AS example(previous_title, title)
WHERE task.title = example.previous_title
  AND task.subject_id = '99353050-bf4f-5532-a07e-cef3c074b5dd'
  AND task.source = 'LOCAL';
