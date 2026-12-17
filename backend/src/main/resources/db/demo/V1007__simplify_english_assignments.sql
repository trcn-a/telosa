UPDATE tasks AS task
SET title = example.title, description = ''
FROM (VALUES
    ('Лист викладачу англійською', 'Написати лист'),
    ('Усна розповідь про свій тиждень', 'Підготувати усну розповідь'),
    ('Тест із Past Simple і Present Perfect', 'Пройти тест із граматики'),
    ('Вправи на лексику про подорожі', 'Вивчити нові слова'),
    ('Читання статті про дистанційну роботу', 'Прочитати текст'),
    ('Аудіювання «На вокзалі»', 'Виконати аудіювання')
) AS example(previous_title, title)
WHERE task.title = example.previous_title
  AND task.subject_id = '99353050-bf4f-5532-a07e-cef3c074b5dd'
  AND task.source = 'LOCAL';
