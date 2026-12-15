package app;

import config.DatabaseConfig;

import sql.LabRepository;

import model.LabWork;
import model.Report;

import rules.ByFileNameRule;
import rules.ByResourceTypeRule;

import scene.ArScene;
import scene.MethodologyService;
import scene.SafetyBriefingService;
import scene.SceneAsset;
import scene.SceneObject;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public final class Main {

    private static final MethodologyService methodology = new MethodologyService();

    private Main() {
    }

    public static void main(String[] args) {
        String selectedLabId = args.length > 0 ? args[0].trim() : "LAB_01";

        DatabaseConfig config = new DatabaseConfig();
        try (LabRepository repo = new LabRepository(config)) {
            runMenu(repo, selectedLabId);
        } catch (SQLException e) {
            System.err.println("Ошибка работы с базой данных: " + e.getMessage());
            if (e.getNextException() != null) {
                System.err.println("  причина: " + e.getNextException().getMessage());
            }
            System.exit(1);
        }
    }

    private static void runMenu(LabRepository repo, String selectedLabId) throws SQLException {
        SafetyBriefingService briefing = new SafetyBriefingService();
        Scanner scanner = new Scanner(System.in, java.nio.charset.StandardCharsets.UTF_8);

        while (true) {
            System.out.println("\nИнформационная система поддержки лабораторных работ");
            System.out.println("Текущая работа: " + selectedLabId);
            System.out.println("1. Проверить комплектность AR-ресурсов для работы");
            System.out.println("2. Восстановить стандартную расстановку объектов сцены");
            System.out.println("3. Просмотреть методические указания");
            System.out.println("4. Просмотреть инструктаж по ТБ");
            System.out.println("5. Зарегистрировать доступный AR-файл");
            System.out.println("6. Поставить оценку за отчёт");
            System.out.println("7. Сдать отчёт по работе");
            System.out.println("8. Покинуть программу");
            System.out.print("Выберите действие (1-8): ");
            String choice;
            if (!scanner.hasNextLine()) {
                System.out.println();
                break;
            }
            choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> doCheckAssets(repo, selectedLabId);
                    case "2" -> doResetScene(repo, selectedLabId);
                    case "3" -> doMethodology(repo, selectedLabId);
                    case "4" -> briefing.conduct();
                    case "5" -> doRegisterFile(repo, scanner);
                    case "6" -> doSetGrade(repo, scanner);
                    case "7" -> doSubmitReport(repo, scanner);
                    case "8" -> {
                        return;
                    }
                    default -> System.out.println("Неверный ввод.");
                }
            } catch (SQLException e) {
                System.out.println("Операция не выполнена: " + e.getMessage());
            }
        }
    }

    // 1. Проверка AR-ресурсов
    private static void doCheckAssets(LabRepository repo, String labWorkId) throws SQLException {
        List<SceneAsset> required = repo.findSceneAssets(labWorkId);
        if (required.isEmpty()) {
            System.out.println("Для работы " + labWorkId + " не зарегистрировано AR-ресурсов.");
            return;
        }
        ArScene scene = new ArScene(List.of(), Map.of());
        scene.setAvailableFiles(repo.findAvailableFiles());
        boolean ok = scene.checkAssets(required, new ByFileNameRule());
        if (ok) {
            System.out.println("Все необходимые AR-ресурсы присутствуют.");
        } else {
            System.out.println("Комплектность не полная. Проведение работы невозможно.");
        }
        boolean okType = scene.checkAssets(required, new ByResourceTypeRule());
        if (ok && okType) {
            System.out.println("Проверка соответствия типов пройдена.");
        }
    }

    // 2. Сброс сцены
    private static void doResetScene(LabRepository repo, String labWorkId) throws SQLException {
        int restored = repo.resetScene(labWorkId);
        System.out.println("Объектов возвращено на исходные позиции: " + restored + ".");
        for (SceneObject obj : repo.findSceneObjects(labWorkId)) {
            System.out.println("Объект " + obj.getId()
                    + ": X=" + obj.getPosX() + ", Y=" + obj.getPosY());
        }
    }

    // 3. Методические указания
    private static void doMethodology(LabRepository repo, String labWorkId) throws SQLException {
        LabWork work = repo.findLabWork(labWorkId);
        if (work == null) {
            System.out.println("Работа " + labWorkId + " не найдена.");
            return;
        }
        List<Report> reports = repo.findReportsByLabWork(labWorkId);
        methodology.generate(work, reports);
    }

    // 5. Регистрация файла (запись в БД, ON CONFLICT DO NOTHING)
    private static void doRegisterFile(LabRepository repo, Scanner scanner) throws SQLException {
        System.out.print("Имя файла (например, marker.png): ");
        String fileName = scanner.nextLine().trim();
        if (fileName.isBlank()) {
            System.out.println("Имя файла не может быть пустым.");
            return;
        }
        boolean added = repo.registerAvailableFile(fileName);
        System.out.println(added
                ? "Файл " + fileName + " зарегистрирован."
                : "Файл " + fileName + " уже был зарегистрирован ранее.");
    }

    // 6. Поставить оценку
    private static void doSetGrade(LabRepository repo, Scanner scanner) throws SQLException {
        System.out.print("ID отчёта (например, R_01): ");
        String reportId = scanner.nextLine().trim();
        System.out.print("Оценка (1-5, зачёт, незачёт): ");
        String grade = scanner.nextLine().trim();
        boolean ok = repo.setReportGrade(reportId, grade);
        System.out.println(ok
                ? "Оценка сохранена."
                : "Отчёт " + reportId + " не найден.");
    }

    // 7. Сдать отчёт
    private static void doSubmitReport(LabRepository repo, Scanner scanner) throws SQLException {
        System.out.print("ID нового отчёта (например, R_03): ");
        String reportId = scanner.nextLine().trim();
        System.out.print("ID студента (например, ST_01): ");
        String studentId = scanner.nextLine().trim();
        System.out.print("ID работы (например, LAB_01): ");
        String labWorkId = scanner.nextLine().trim();
        System.out.print("Дата сдачи (YYYY-MM-DD): ");
        String date = scanner.nextLine().trim();
        System.out.print("Оценка (можно пусто): ");
        String grade = scanner.nextLine().trim();
        repo.submitReport(reportId, studentId, labWorkId, date, grade);
        System.out.println("Отчёт " + reportId + " сохранён.");
    }
}