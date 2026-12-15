-- Тестовые запросы КТ4

-- 1. Полный состав участников с раскрытием ролей
SELECT p.id, p.full_name, p.person_type,
       s.group_number, s.login,
       t.position, t.department
FROM person p
LEFT JOIN student s ON s.person_id = p.id
LEFT JOIN teacher t ON t.person_id = p.id
ORDER BY p.person_type, p.id;

-- 2. Лабораторные работы с автором.
SELECT lw.id, lw.title, lw.description,
       t.person_id AS author_id, p.full_name AS author_name
FROM lab_work lw
JOIN teacher t  ON t.person_id = lw.author_id
JOIN person p   ON p.id = t.person_id
ORDER BY lw.id;

-- 3. Комплектация работы
SELECT es.id AS kit_id, es.lab_work_id, e.id AS equipment_id,
       e.name, e.type, es.quantity
FROM equipment_set es
JOIN equipment e ON e.id = es.equipment_id
WHERE es.lab_work_id = :lab_work_id
ORDER BY e.name;

-- 4. Отчёты по работе
SELECT r.id, r.student_id, p.full_name AS student_name,
       s.group_number, r.lab_work_id, r.submission_date, r.grade
FROM report r
JOIN student s ON s.person_id = r.student_id
JOIN person  p ON p.id = r.student_id
WHERE r.lab_work_id = 'LAB_01'
ORDER BY r.submission_date, r.id;

-- 5. Проверка комплектности AR-ресурсов
SELECT sa.id, sa.lab_work_id, sa.file_name, sa.resource_type,
       af.id IS NOT NULL AS is_available
FROM scene_asset sa
LEFT JOIN available_file af ON LOWER(af.file_name) = LOWER(sa.file_name)
WHERE sa.lab_work_id = 'LAB_01'
ORDER BY sa.id;

-- 6. Состояние объектов сцены до/после resetScene.
SELECT id, lab_work_id, equipment_id,
       pos_x, pos_y, initial_x, initial_y,
       (pos_x = initial_x AND pos_y = initial_y) AS on_initial
FROM scene_object
WHERE lab_work_id = 'LAB_01'
ORDER BY id;

-- 7. Сводка: сколько объектов каждой работы не на эталоне
SELECT lab_work_id,
       COUNT(*) AS total_objects,
       COUNT(*) FILTER (WHERE pos_x <> initial_x OR pos_y <> initial_y) AS shifted
FROM scene_object
GROUP BY lab_work_id
ORDER BY lab_work_id;

-- 8. Поиск дубликатов комплектации
SELECT lab_work_id, equipment_id, COUNT(*) AS cnt
FROM equipment_set
GROUP BY lab_work_id, equipment_id
HAVING COUNT(*) > 1;

-- 9. Нарушение инварианта студента «contact == login»
SELECT p.id, p.contact, s.login
FROM person p
JOIN student s ON s.person_id = p.id
WHERE p.contact <> s.login;

-- 10. Ресурсы работы с проверкой соответствия расширения типу
SELECT id, file_name, resource_type,
       LOWER(RIGHT(file_name, 3)) AS ext,
       CASE
           WHEN resource_type = 'MODEL_3D' AND LOWER(RIGHT(file_name,3)) = 'glb' THEN true
           WHEN resource_type = 'AR_MARKER' AND LOWER(RIGHT(file_name,3)) = 'png' THEN true
           ELSE false
       END AS type_matches_ext
FROM scene_asset
ORDER BY id;

-- 11. Студенты и количество сданных отчётов
SELECT s.person_id AS student_id, p.full_name,
       COUNT(r.id) AS reports_count
FROM student s
JOIN person  p ON p.id = s.person_id
LEFT JOIN report r ON r.student_id = s.person_id
GROUP BY s.person_id, p.full_name
ORDER BY reports_count DESC, p.full_name;
