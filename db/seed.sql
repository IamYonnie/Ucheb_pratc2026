-- Демонстрационные данные КТ4 (seed.sql)
DELETE FROM available_file;
DELETE FROM scene_object;
DELETE FROM scene_asset;
DELETE FROM report;
DELETE FROM equipment_set;
DELETE FROM equipment;
DELETE FROM lab_work;
DELETE FROM student;
DELETE FROM teacher;
DELETE FROM person;

-- 1. Участники
-- Преподаватель
INSERT INTO person (id, full_name, contact, person_type) VALUES
    ('T_01', 'Синицын Анатолий Васильевич', '', 'TEACHER');
INSERT INTO teacher (person_id, position, department) VALUES
    ('T_01', 'Старший преподаватель', 'Кафедра игровой индустрии');

-- Студент
INSERT INTO person (id, full_name, contact, person_type) VALUES
    ('ST_01', 'Горовенко Варвара Дмитриевна', 'gorovenko', 'STUDENT');
INSERT INTO student (person_id, group_number, login) VALUES
    ('ST_01', 'ИКБО-31-24', 'gorovenko');

-- Второй студент (для теста)
INSERT INTO person (id, full_name, contact, person_type) VALUES
    ('ST_02', 'Иванов Пётр Сергеевич', 'ivanov_ps', 'STUDENT');
INSERT INTO student (person_id, group_number, login) VALUES
    ('ST_02', 'ИКБО-31-24', 'ivanov_ps');

-- 2. Лабораторные работы
INSERT INTO lab_work (id, title, description, author_id) VALUES
    ('LAB_01', 'Изучение строения клетки',
     'Подготовить микроскоп и препараты, провести наблюдение через AR-сцену.', 'T_01'),
    ('LAB_02', 'Реакция нейтрализации',
     'Использовать реактивы и индикаторы, визуализировать реакцию в AR.', 'T_01');

-- 3. Оборудование
INSERT INTO equipment (id, name, type) VALUES
    ('EQ_01', 'Микроскоп', 'INSTRUMENT'),
    ('EQ_02', 'Предметные стёкла', 'CONSUMABLE'),
    ('EQ_03', 'Реактивы', 'REAGENT'),
    ('EQ_04', 'Пробирки', 'CONSUMABLE');

-- 4. Комплектация
-- LAB_01
INSERT INTO equipment_set (id, lab_work_id, equipment_id, quantity) VALUES
    ('KIT_01', 'LAB_01', 'EQ_01', 1),
    ('KIT_02', 'LAB_01', 'EQ_02', 5),
    ('KIT_03', 'LAB_01', 'EQ_03', 1);
-- LAB_02
INSERT INTO equipment_set (id, lab_work_id, equipment_id, quantity) VALUES
    ('KIT_04', 'LAB_02', 'EQ_03', 2),
    ('KIT_05', 'LAB_02', 'EQ_04', 3);

-- 5. Отчёты
INSERT INTO report (id, student_id, lab_work_id, submission_date, grade) VALUES
    ('R_01', 'ST_01', 'LAB_01', '2026-11-21', '5'),
    ('R_02', 'ST_02', 'LAB_01', '2026-11-21', '4');

-- 6. AR-ресурсы
-- LAB_01
INSERT INTO scene_asset (id, lab_work_id, file_name, resource_type) VALUES
    ('AR_01', 'LAB_01', 'microscope.glb', 'MODEL_3D'),
    ('AR_02', 'LAB_01', 'slides.glb',     'MODEL_3D'),
    ('AR_03', 'LAB_01', 'marker.png',     'AR_MARKER');
-- LAB_02
INSERT INTO scene_asset (id, lab_work_id, file_name, resource_type) VALUES
    ('AR_04', 'LAB_02', 'reagents.glb',  'MODEL_3D'),
    ('AR_05', 'LAB_02', 'tubes.glb',     'MODEL_3D');

-- 7. Объекты сцены
-- LAB_01
INSERT INTO scene_object (id, lab_work_id, equipment_id, pos_x, pos_y, initial_x, initial_y) VALUES
    ('obj_1', 'LAB_01', 'EQ_01', 15, 45, 0, 0),
    ('obj_2', 'LAB_01', 'EQ_02', 80, 90, 0, 0);
-- LAB_02
INSERT INTO scene_object (id, lab_work_id, equipment_id, pos_x, pos_y, initial_x, initial_y) VALUES
    ('obj_3', 'LAB_02', 'EQ_03', 0, 0, 0, 0);

-- 8. Доступные файлы
INSERT INTO available_file (file_name) VALUES
    ('microscope.glb'),
    ('slides.glb'),
    ('reagents.glb'),
    ('tubes.glb');
