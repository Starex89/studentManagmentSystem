package studentmanagementsystem.database;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import studentmanagementsystem.models.Student;

public class DatabaseConnection {
    // Используем параметры для избежания блокировок
    private static final String URL = "jdbc:sqlite:students.db?journal_mode=WAL&synchronous=NORMAL";

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    public static void initDatabase() {
        // Сначала пытаемся удалить старые lock-файлы
        deleteLockFiles();

        // Создаем таблицу с правильной структурой
        String sql = """
            CREATE TABLE IF NOT EXISTS students (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE,
                age INTEGER NOT NULL,
                courseNumber INTEGER NOT NULL
            )
            """;

        try (Connection conn = connect();
             Statement stmt = conn.createStatement()) {

            // Удаляем старую таблицу если она существует с неправильной структурой
            try {
                stmt.execute("DROP TABLE IF EXISTS students");
            } catch (SQLException e) {
                // Игнорируем, если таблицы нет
            }

            // Создаем новую таблицу
            stmt.execute(sql);
            System.out.println(" База данных инициализирована");

            // Проверяем, есть ли данные
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) as count FROM students");
            if (rs.next() && rs.getInt("count") == 0) {
                System.out.println(" Таблица пуста, создаем тестовые данные...");
                createTestData(conn); // Передаем существующее соединение
            } else {
                System.out.println(" В базе уже есть " + rs.getInt("count") + " студентов");
            }

        } catch (SQLException e) {
            System.err.println(" Ошибка инициализации БД: " + e.getMessage());
            System.err.println("Попробуйте удалить файл students.db вручную");
        }
    }

    private static void deleteLockFiles() {
        try {
            java.nio.file.Files.deleteIfExists(
                    java.nio.file.Paths.get("students.db-shm")
            );
            java.nio.file.Files.deleteIfExists(
                    java.nio.file.Paths.get("students.db-wal")
            );
            System.out.println(" Lock-файлы удалены (если существовали)");
        } catch (Exception e) {
            // Игнорируем ошибки удаления
        }
    }

    private static void createTestData(Connection conn) {
        System.out.println(" Добавление тестовых данных...");

        // Используем batch-вставку для скорости и избежания блокировок
        String[][] testStudents = {
                {"Иван Иванов", "ivan.ivanov@mail.ru", "20", "1"},
                {"Мария Петрова", "maria.petrova@gmail.com", "21", "2"},
                {"Алексей Сидоров", "alex.sidorov@yandex.ru", "22", "3"},
                {"Екатерина Смирнова", "kate.smirnova@mail.ru", "19", "1"},
                {"Дмитрий Кузнецов", "dmitry.kuznetsov@gmail.com", "23", "4"},
                {"Анна Васнецова", "anna.vasnecova@yandex.ru", "20", "2"},
                {"Сергей Попов", "sergey.popov@mail.ru", "24", "3"},
                {"Ольга Николаева", "olga.nikolaeva@gmail.com", "21", "4"},
                {"Павел Федоров", "pavel.fedorov@yandex.ru", "22", "1"},
                {"Наталья Морозова", "natalia.morozova@mail.ru", "20", "2"}
        };

        try {
            conn.setAutoCommit(false); // Начинаем транзакцию

            String sql = "INSERT INTO students(name, email, age, courseNumber) VALUES(?, ?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(sql);

            int addedCount = 0;
            for (String[] studentData : testStudents) {
                pstmt.setString(1, studentData[0]);
                pstmt.setString(2, studentData[1]);
                pstmt.setInt(3, Integer.parseInt(studentData[2]));
                pstmt.setInt(4, Integer.parseInt(studentData[3]));
                pstmt.addBatch();
                addedCount++;
            }

            // Выполняем все вставки разом
            pstmt.executeBatch();
            conn.commit(); // Подтверждаем транзакцию

            pstmt.close();
            System.out.println(" Успешно добавлено студентов: " + addedCount);

            // Показываем статистику
            showStatistics(conn);

        } catch (SQLException e) {
            System.err.println(" Ошибка при добавлении тестовых данных: " + e.getMessage());
            try {
                conn.rollback(); // Откатываем при ошибке
            } catch (SQLException ex) {
                System.err.println(" Ошибка отката транзакции: " + ex.getMessage());
            }
        } finally {
            try {
                conn.setAutoCommit(true); // Возвращаем авто-коммит
            } catch (SQLException e) {
                // Игнорируем
            }
        }
    }

    private static void showStatistics(Connection conn) {
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery("""
                SELECT
                    courseNumber,
                    COUNT(*) as count,
                    MIN(age) as min_age,
                    MAX(age) as max_age,
                    AVG(age) as avg_age
                FROM students
                GROUP BY courseNumber
                ORDER BY courseNumber
                """);

            System.out.println("\n СТАТИСТИКА ПО КУРСАМ:");
            System.out.println("══════════════════════════════════════════════");
            System.out.println(" Курс | Студентов | Мин.возраст | Макс.возраст | Ср.возраст");
            System.out.println("──────┼───────────┼─────────────┼──────────────┼────────────");

            while (rs.next()) {
                int course = rs.getInt("courseNumber");
                int count = rs.getInt("count");
                int minAge = rs.getInt("min_age");
                int maxAge = rs.getInt("max_age");
                double avgAge = rs.getDouble("avg_age");

                System.out.printf(" %4d | %9d | %11d | %12d | %10.1f %n",
                        course, count, minAge, maxAge, avgAge);
            }

            // Общая статистика
            rs = stmt.executeQuery("SELECT COUNT(*) as total, AVG(age) as avg_age FROM students");
            if (rs.next()) {
                System.out.println("══════════════════════════════════════════════");
                System.out.println(" ОБЩАЯ СТАТИСТИКА:");
                System.out.println(" Всего студентов: " + rs.getInt("total"));
                System.out.println(" Средний возраст: " + String.format("%.1f", rs.getDouble("avg_age")));
            }

        } catch (SQLException e) {
            System.err.println(" Ошибка получения статистики: " + e.getMessage());
        }
    }

    public static List<Student> getAllStudents() {
        List<Student> students = new ArrayList<>();
        String sql = "SELECT * FROM students ORDER BY name";

        try (Connection conn = connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Student student = new Student();
                student.setId(rs.getInt("id"));
                student.setName(rs.getString("name"));
                student.setEmail(rs.getString("email"));
                student.setAge(rs.getInt("age"));
                student.setCourseNumber(rs.getInt("courseNumber"));
                students.add(student);
            }
        } catch (SQLException e) {
            System.err.println(" Ошибка получения студентов: " + e.getMessage());
        }
        return students;
    }

    public static boolean addStudent(Student student) {
        String sql = "INSERT INTO students(name, email, age, courseNumber) VALUES(?, ?, ?, ?)";

        try (Connection conn = connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, student.getName());
            pstmt.setString(2, student.getEmail());
            pstmt.setInt(3, student.getAge());
            pstmt.setInt(4, student.getCourseNumber());

            int rows = pstmt.executeUpdate();
            return rows > 0;

        } catch (SQLException e) {
            System.err.println(" Ошибка добавления студента: " + e.getMessage());
            return false;
        }
    }

    public static boolean updateStudent(Student student) {
        String sql = "UPDATE students SET name = ?, email = ?, age = ?, courseNumber = ? WHERE id = ?";

        try (Connection conn = connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, student.getName());
            pstmt.setString(2, student.getEmail());
            pstmt.setInt(3, student.getAge());
            pstmt.setInt(4, student.getCourseNumber());
            pstmt.setInt(5, student.getId());

            int rows = pstmt.executeUpdate();
            return rows > 0;

        } catch (SQLException e) {
            System.err.println(" Ошибка обновления студента: " + e.getMessage());
            return false;
        }
    }

    public static boolean deleteStudent(int id) {
        String sql = "DELETE FROM students WHERE id = ?";

        try (Connection conn = connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, id);
            int rows = pstmt.executeUpdate();
            return rows > 0;

        } catch (SQLException e) {
            System.err.println(" Ошибка удаления студента: " + e.getMessage());
            return false;
        }
    }

    public static List<Student> searchStudents(String criteria, String value) {
        List<Student> students = new ArrayList<>();
        String sql;

        switch (criteria) {
            case "courseNumber":
                sql = "SELECT * FROM students WHERE courseNumber = ? ORDER BY name";
                break;
            case "age":
                sql = "SELECT * FROM students WHERE age = ? ORDER BY name";
                break;
            case "email":
                sql = "SELECT * FROM students WHERE email LIKE ? ORDER BY name";
                break;
            case "name":
                sql = "SELECT * FROM students WHERE name LIKE ? ORDER BY name";
                break;
            default:
                return students;
        }

        try (Connection conn = connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            if (criteria.equals("age") || criteria.equals("courseNumber")) {
                pstmt.setInt(1, Integer.parseInt(value));
            } else {
                pstmt.setString(1, "%" + value + "%");
            }

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Student student = new Student();
                    student.setId(rs.getInt("id"));
                    student.setName(rs.getString("name"));
                    student.setEmail(rs.getString("email"));
                    student.setAge(rs.getInt("age"));
                    student.setCourseNumber(rs.getInt("courseNumber"));
                    students.add(student);
                }
            }
        } catch (SQLException | NumberFormatException e) {
            System.err.println(" Ошибка поиска: " + e.getMessage());
        }
        return students;
    }


}