package sql;

import config.DatabaseConfig;

import model.Equipment;
import model.EquipmentSet;
import model.LabWork;
import model.Person;
import model.Report;
import model.Student;
import model.Teacher;

import scene.SceneAsset;
import scene.SceneObject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LabRepository implements AutoCloseable {

    private final Connection connection;
    private final DatabaseConfig config;

    public LabRepository(DatabaseConfig config) throws SQLException {
        this.config = config;
        this.connection = config.open();
    }

    @Override
    public void close() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }

    // Чтение: участники
    public Teacher findTeacher(String id) throws SQLException {
        String sql = "SELECT p.id, p.full_name, t.position, t.department "
                + "FROM person p JOIN teacher t ON t.person_id = p.id WHERE p.id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Teacher(rs.getString("id"), rs.getString("full_name"),
                            rs.getString("position"), rs.getString("department"));
                }
            }
        }
        return null;
    }

    /** Все преподаватели. */
    public List<Teacher> findAllTeachers() throws SQLException {
        List<Teacher> result = new ArrayList<>();
        String sql = "SELECT p.id, p.full_name, t.position, t.department "
                + "FROM person p JOIN teacher t ON t.person_id = p.id ORDER BY p.id";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Teacher(rs.getString("id"), rs.getString("full_name"),
                        rs.getString("position"), rs.getString("department")));
            }
        }
        return result;
    }

    /** Все студенты. */
    public List<Student> findAllStudents() throws SQLException {
        List<Student> result = new ArrayList<>();
        String sql = "SELECT p.id, p.full_name, p.contact, s.group_number, s.login "
                + "FROM person p JOIN student s ON s.person_id = p.id ORDER BY p.id";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                // contact в БД == login (инвариант КТ3); передаём login как contact.
                result.add(new Student(rs.getString("id"), rs.getString("full_name"),
                        rs.getString("group_number"), rs.getString("login")));
            }
        }
        return result;
    }

    // Чтение: лабораторные работы с комплектацией
    public LabWork findLabWork(String labWorkId) throws SQLException {
        // Сначала автор работы.
        String authorSql = "SELECT lw.id, lw.title, lw.description, lw.author_id, "
                + "p.full_name, t.position, t.department "
                + "FROM lab_work lw "
                + "JOIN teacher t ON t.person_id = lw.author_id "
                + "JOIN person p ON p.id = t.person_id "
                + "WHERE lw.id = ?";
        LabWork work;
        try (PreparedStatement ps = connection.prepareStatement(authorSql)) {
            ps.setString(1, labWorkId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Teacher author = new Teacher(rs.getString("author_id"),
                        rs.getString("full_name"), rs.getString("position"),
                        rs.getString("department"));
                work = new LabWork(rs.getString("id"), rs.getString("title"),
                        rs.getString("description"), author);
            }
        }
        loadEquipmentSets(work);
        return work;
    }

    /** Дозагрузить комплектацию в уже созданный объект LabWork. */
    private void loadEquipmentSets(LabWork work) throws SQLException {
        String sql = "SELECT es.id AS kit_id, es.quantity, "
                + "e.id AS eq_id, e.name AS eq_name, e.type AS eq_type "
                + "FROM equipment_set es JOIN equipment e ON e.id = es.equipment_id "
                + "WHERE es.lab_work_id = ? ORDER BY e.name";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, work.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Equipment eq = new Equipment(rs.getString("eq_id"),
                            rs.getString("eq_name"),
                            Equipment.Type.valueOf(rs.getString("eq_type")));
                    work.addEquipment(rs.getString("kit_id"), eq, rs.getInt("quantity"));
                }
            }
        }
    }

    /** Все работы без комплектации */
    public List<LabWork> findAllLabWorks() throws SQLException {
        List<LabWork> result = new ArrayList<>();
        String sql = "SELECT lw.id, lw.title, lw.description, lw.author_id, "
                + "p.full_name, t.position, t.department "
                + "FROM lab_work lw "
                + "JOIN teacher t ON t.person_id = lw.author_id "
                + "JOIN person p ON p.id = t.person_id ORDER BY lw.id";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Teacher author = new Teacher(rs.getString("author_id"),
                        rs.getString("full_name"), rs.getString("position"),
                        rs.getString("department"));
                result.add(new LabWork(rs.getString("id"), rs.getString("title"),
                        rs.getString("description"), author));
            }
        }
        return result;
    }

    // Чтение: AR-ресурсы, объекты сцены, доступные файлы
    /** AR-ресурсы для работы. */
    public List<SceneAsset> findSceneAssets(String labWorkId) throws SQLException {
        List<SceneAsset> result = new ArrayList<>();
        String sql = "SELECT id, lab_work_id, file_name, resource_type "
                + "FROM scene_asset WHERE lab_work_id = ? ORDER BY id";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, labWorkId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new SceneAsset(rs.getString("id"),
                            rs.getString("lab_work_id"), rs.getString("file_name"),
                            SceneAsset.ResourceType.valueOf(rs.getString("resource_type"))));
                }
            }
        }
        return result;
    }

    /** Объекты сцены для работы. */
    public List<SceneObject> findSceneObjects(String labWorkId) throws SQLException {
        List<SceneObject> result = new ArrayList<>();
        String sql = "SELECT id, lab_work_id, equipment_id, "
                + "pos_x, pos_y, initial_x, initial_y "
                + "FROM scene_object WHERE lab_work_id = ? ORDER BY id";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, labWorkId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new SceneObject(rs.getString("id"),
                            rs.getString("lab_work_id"), rs.getString("equipment_id"),
                            rs.getInt("pos_x"), rs.getInt("pos_y"),
                            rs.getInt("initial_x"), rs.getInt("initial_y")));
                }
            }
        }
        return result;
    }

    /** Доступные файлы */
    public List<String> findAvailableFiles() throws SQLException {
        List<String> result = new ArrayList<>();
        String sql = "SELECT file_name FROM available_file ORDER BY file_name";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(rs.getString("file_name"));
            }
        }
        return result;
    }

    // Чтение: отчёты

    /** Все отчёты*/
    public List<Report> findAllReports() throws SQLException {
        List<Report> result = new ArrayList<>();
        Map<String, Student> students = new LinkedHashMap<>();
        Map<String, LabWork> works = new LinkedHashMap<>();
        String sql = "SELECT r.id, r.submission_date, r.grade, "
                + "s.person_id AS student_id, p.full_name AS student_name, "
                + "s.group_number, s.login, "
                + "lw.id AS lab_id, lw.title, lw.description, lw.author_id, "
                + "ap.full_name AS author_name, at2.position, at2.department "
                + "FROM report r "
                + "JOIN student s ON s.person_id = r.student_id "
                + "JOIN person p ON p.id = r.student_id "
                + "JOIN lab_work lw ON lw.id = r.lab_work_id "
                + "JOIN teacher at2 ON at2.person_id = lw.author_id "
                + "JOIN person ap ON ap.id = at2.person_id "
                + "ORDER BY r.submission_date, r.id";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String studentId = rs.getString("student_id");
                Student student = students.computeIfAbsent(studentId, k -> {
                    try {
                        return new Student(k, rs.getString("student_name"),
                                rs.getString("group_number"), rs.getString("login"));
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                });
                String labId = rs.getString("lab_id");
                LabWork work = works.get(labId);
                if (work == null) {
                    Teacher author;
                    try {
                        author = new Teacher(rs.getString("author_id"),
                                rs.getString("author_name"), rs.getString("position"),
                                rs.getString("department"));
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                    work = new LabWork(labId, rs.getString("title"),
                            rs.getString("description"), author);
                    works.put(labId, work);
                }
                result.add(new Report(rs.getString("id"), student, work,
                        rs.getString("submission_date"), rs.getString("grade")));
            }
        }
        return result;
    }

    /** Отчёты конкретной работы */
    public List<Report> findReportsByLabWork(String labWorkId) throws SQLException {
        List<Report> all = findAllReports();
        List<Report> filtered = new ArrayList<>();
        for (Report r : all) {
            if (r.getLabWork().getId().equals(labWorkId)) {
                filtered.add(r);
            }
        }
        return filtered;
    }

    // Изменяющие операции (транзакции)
    /** Сброс объектов сцены на эталонные позиции */
    public int resetScene(String labWorkId) throws SQLException {
        boolean wasAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        int restored = 0;
        try {
            String sql = "UPDATE scene_object SET pos_x = initial_x, pos_y = initial_y "
                    + "WHERE lab_work_id = ? AND (pos_x <> initial_x OR pos_y <> initial_y)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, labWorkId);
                restored = ps.executeUpdate();
            }
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(wasAutoCommit);
        }
        return restored;
    }

    /** Зарегистрировать доступный файл */
    public boolean registerAvailableFile(String fileName) throws SQLException {
        String sql = "INSERT INTO available_file (file_name) VALUES (?) "
                + "ON CONFLICT (file_name) DO NOTHING";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, fileName);
            return ps.executeUpdate() > 0;
        }
    }

    /** Поставить оценку за отчёт */
    public boolean setReportGrade(String reportId, String grade) throws SQLException {
        boolean wasAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            String sql = "UPDATE report SET grade = ? WHERE id = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, grade);
                ps.setString(2, reportId);
                int n = ps.executeUpdate();
                connection.commit();
                return n > 0;
            }
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(wasAutoCommit);
        }
    }

    /** Сдача отчёта */
    public String submitReport(String reportId, String studentId, String labWorkId,
                               String submissionDate, String grade) throws SQLException {
        boolean wasAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            String sql = "INSERT INTO report (id, student_id, lab_work_id, submission_date, grade) "
                    + "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, reportId);
                ps.setString(2, studentId);
                ps.setString(3, labWorkId);
                ps.setDate(4, java.sql.Date.valueOf(submissionDate));
                ps.setString(5, grade == null ? "" : grade);
                ps.executeUpdate();
            }
            connection.commit();
            return reportId;
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(wasAutoCommit);
        }
    }

    /** Добавить позицию в комплект работы */
    public boolean addEquipmentToLabWork(String kitId, String labWorkId,
                                         String equipmentId, int quantity) throws SQLException {
        boolean wasAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            String sql = "INSERT INTO equipment_set (id, lab_work_id, equipment_id, quantity) "
                    + "VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, kitId);
                ps.setString(2, labWorkId);
                ps.setString(3, equipmentId);
                ps.setInt(4, quantity);
                ps.executeUpdate();
            }
            connection.commit();
            return true;
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(wasAutoCommit);
        }
    }
}