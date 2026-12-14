-- Физическая модель данных КТ4
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'short_text') THEN
        CREATE DOMAIN short_text AS varchar(120) NOT NULL;
    END IF;
END $$;

-- 1. Участники процесса (Student, Teacher — наследники Person)
CREATE TABLE person (
    id            short_text PRIMARY KEY,
    full_name     short_text,
    contact       varchar(120) NOT NULL DEFAULT '',
    person_type   varchar(10)  NOT NULL
        CHECK (person_type IN ('STUDENT', 'TEACHER')),
    UNIQUE (person_type, contact)
);

-- Студент
CREATE TABLE student (
    person_id     short_text PRIMARY KEY REFERENCES person(id) ON DELETE CASCADE,
    group_number  short_text,
    login         short_text,
    UNIQUE (login)
);

-- Преподаватель
CREATE TABLE teacher (
    person_id     short_text PRIMARY KEY REFERENCES person(id) ON DELETE CASCADE,
    position      short_text,
    department    short_text
);

-- 2. Лабораторная работа
CREATE TABLE lab_work (
    id            short_text PRIMARY KEY,
    title         short_text,
    description   varchar(400) NOT NULL DEFAULT '',
    author_id     short_text NOT NULL
        REFERENCES teacher(person_id) ON DELETE RESTRICT
);

-- 3. Оборудование (справочник) и тип оборудования
CREATE TABLE equipment (
    id            short_text PRIMARY KEY,
    name          short_text,
    type          varchar(12) NOT NULL
        CHECK (type IN ('INSTRUMENT', 'CONSUMABLE', 'REAGENT'))
);

-- 4. Комплектация лабораторной работы (связь M:N между LabWork и Equipment)
CREATE TABLE equipment_set (
    id            short_text PRIMARY KEY,
    lab_work_id   short_text NOT NULL
        REFERENCES lab_work(id) ON DELETE CASCADE,
    equipment_id  short_text NOT NULL
        REFERENCES equipment(id) ON DELETE RESTRICT,
    quantity      integer NOT NULL CHECK (quantity >= 1),
    UNIQUE (lab_work_id, equipment_id)
);

-- 5. Отчёт по лабораторной работе
CREATE TABLE report (
    id              short_text PRIMARY KEY,
    student_id      short_text NOT NULL
        REFERENCES student(person_id) ON DELETE RESTRICT,
    lab_work_id     short_text NOT NULL
        REFERENCES lab_work(id) ON DELETE CASCADE,
    submission_date date NOT NULL,
    grade           varchar(10) NOT NULL DEFAULT ''
        CHECK (grade = '' OR grade ~ '^[1-5]$|^[1-5]\.[0-9]$|зачёт|незачёт$'),
    UNIQUE (student_id, lab_work_id, submission_date)
);

-- 6. AR-ресурсы сцены
CREATE TABLE scene_asset (
    id            short_text PRIMARY KEY,
    lab_work_id   short_text NOT NULL
        REFERENCES lab_work(id) ON DELETE CASCADE,
    file_name     short_text,
    resource_type varchar(12) NOT NULL
        CHECK (resource_type IN ('MODEL_3D', 'AR_MARKER')),
    UNIQUE (lab_work_id, file_name)
);

-- 7. Объекты на AR-сцене
CREATE TABLE scene_object (
    id            short_text PRIMARY KEY,
    lab_work_id   short_text NOT NULL
        REFERENCES lab_work(id) ON DELETE CASCADE,
    equipment_id  short_text NOT NULL
        REFERENCES equipment(id) ON DELETE RESTRICT,
    pos_x         integer NOT NULL CHECK (pos_x BETWEEN 0 AND 1000),
    pos_y         integer NOT NULL CHECK (pos_y BETWEEN 0 AND 1000),
    initial_x     integer NOT NULL CHECK (initial_x BETWEEN 0 AND 1000),
    initial_y     integer NOT NULL CHECK (initial_y BETWEEN 0 AND 1000),
    UNIQUE (lab_work_id, id)
);

-- 8. Доступные на устройстве AR-файлы
CREATE TABLE available_file (
    id            serial PRIMARY KEY,
    file_name     short_text UNIQUE,
    registered_at timestamptz NOT NULL DEFAULT now()
);

-- Индексы (обоснованы характером операций)
-- Поиск комплектов по работе
CREATE INDEX idx_equipment_set_lab_work ON equipment_set(lab_work_id);
-- Фильтрация ресурсов/объектов по работе
CREATE INDEX idx_scene_asset_lab_work ON scene_asset(lab_work_id);
CREATE INDEX idx_scene_object_lab_work ON scene_object(lab_work_id);
-- Поиск отчётов по студенту и по работе
CREATE INDEX idx_report_student ON report(student_id);
CREATE INDEX idx_report_lab_work ON report(lab_work_id);
-- Поиск доступного файла
CREATE INDEX idx_available_file_name_ci ON available_file(LOWER(file_name));
