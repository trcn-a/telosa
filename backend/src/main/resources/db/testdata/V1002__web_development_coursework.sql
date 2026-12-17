UPDATE subjects
SET description = 'Лабораторні роботи та модульні тести'
WHERE id = '7d523bfa-47b4-5bc2-a1c2-5d6513c3ad98'
  AND description = 'Сайт-портфоліо';

UPDATE learning_goals
SET title = 'Закрити модуль із веброзробки',
    description = 'Здати три лабораторні роботи й пройти два модульні тести.'
WHERE id = '8801cdba-fc04-53bd-8709-947b1bd9862f'
  AND title = 'Запустити сайт-портфоліо';

UPDATE tasks AS task
SET title = example.title,
    description = example.description,
    task_type = example.task_type,
    initial_task_type = example.task_type
FROM (VALUES
    ('b970bd6d-1e07-5023-9641-0ae35cf8a5a7'::uuid,
     'Підготувати мобільний і десктопний макети портфоліо',
     'Лабораторна №1. Семантична HTML-розмітка',
     'Зверстати сторінку зі статтею, навігацією і таблицею.', 'LABORATORY'),
    ('05627bc9-73fc-5564-875c-c62b47a25e1d',
     'Зверстати адаптивну головну сторінку',
     'Лабораторна №2. Адаптивна верстка',
     'Побудувати сітку на CSS Grid і перевірити її на різних ширинах екрана.', 'LABORATORY'),
    ('ac02a314-8a2c-5fe7-a27d-5f4d17704338',
     'Додати картки проєктів із посиланнями на GitHub',
     'Лабораторна №3. Запити до REST API',
     'Завантажити список записів через fetch і показати стани завантаження та помилки.', 'LABORATORY'),
    ('e360b920-2933-5dc3-b100-32e82d82f805',
     'Налаштувати форму контакту на сайті',
     'Модульний тест №1. HTML і CSS',
     'Повторити семантичну розмітку, каскад і правила адаптивної верстки та пройти тест.', 'EXAM_PREPARATION'),
    ('a1008e20-0ed2-5a2b-be03-44c663f0beb8',
     'Опублікувати портфоліо на GitHub Pages',
     'Модульний тест №2. JavaScript',
     'Повторити DOM, події й асинхронні запити та пройти тест.', 'EXAM_PREPARATION')
) AS example(id, previous_title, title, description, task_type)
WHERE task.id = example.id AND task.title = example.previous_title;
