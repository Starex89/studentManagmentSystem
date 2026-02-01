package studentmanagementsystem.ui;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.net.Socket;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import studentmanagementsystem.models.Student;

public class StudentForm extends JFrame {

    private JTable studentTable;
    private DefaultTableModel tableModel;

    private JTextField txtName, txtEmail, txtAge, txtCourseNumber, txtSearch;
    private JComboBox<String> cmbSearchCriteria;

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Gson gson;

    public StudentForm() {
        initComponents();
        connectToServer();
        loadStudents();
    }

    // ================== СЕРВЕР ==================

    private void connectToServer() {
        try {
            socket = new Socket("localhost", 8888);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            gson = new Gson();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "Не удалось подключиться к серверу: " + e.getMessage());
        }
    }

    // ================== ЗАГРУЗКА ==================

    private void loadStudents() {
        try {
            out.println("GET_ALL");
            String response = in.readLine();

            List<Student> students = gson.fromJson(
                    response,
                    new TypeToken<List<Student>>() {}.getType()
            );

            updateTable(students);

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "Ошибка загрузки студентов: " + e.getMessage());
        }
    }

    // ================== GUI ==================

    private void initComponents() {
        setTitle("Система управления студентами");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLayout(new BorderLayout());

        // -------- Панель ввода --------
        JPanel inputPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        inputPanel.setBorder(BorderFactory.createTitledBorder("Данные студента"));

        txtName = new JTextField();
        txtEmail = new JTextField();
        txtAge = new JTextField();
        txtCourseNumber = new JTextField();

        inputPanel.add(new JLabel("Имя:"));
        inputPanel.add(txtName);
        inputPanel.add(new JLabel("Email:"));
        inputPanel.add(txtEmail);
        inputPanel.add(new JLabel("Возраст:"));
        inputPanel.add(txtAge);
        inputPanel.add(new JLabel("Курс №:"));
        inputPanel.add(txtCourseNumber);

        // -------- Кнопки --------
        JPanel buttonPanel = new JPanel(new FlowLayout());

        JButton btnAdd = new JButton("Добавить");
        JButton btnUpdate = new JButton("Обновить");
        JButton btnDelete = new JButton("Удалить");
        JButton btnClear = new JButton("Очистить");

        buttonPanel.add(btnAdd);
        buttonPanel.add(btnUpdate);
        buttonPanel.add(btnDelete);
        buttonPanel.add(btnClear);

        // -------- Поиск --------
        JPanel searchPanel = new JPanel(new FlowLayout());
        searchPanel.setBorder(BorderFactory.createTitledBorder("Поиск"));

        cmbSearchCriteria = new JComboBox<>(new String[]{
                "name", "email", "age", "courseNumber"
        });
        txtSearch = new JTextField(20);

        JButton btnSearch = new JButton("Найти");
        JButton btnShowAll = new JButton("Показать всех");

        searchPanel.add(new JLabel("Критерий:"));
        searchPanel.add(cmbSearchCriteria);
        searchPanel.add(new JLabel("Значение:"));
        searchPanel.add(txtSearch);
        searchPanel.add(btnSearch);
        searchPanel.add(btnShowAll);

        // -------- Таблица --------
        String[] columns = {"ID", "Имя", "Email", "Возраст", "Курс"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        studentTable = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(studentTable);

        // -------- События --------
        studentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedStudent();
        });

        btnAdd.addActionListener(this::addStudent);
        btnUpdate.addActionListener(this::updateStudent);
        btnDelete.addActionListener(this::deleteStudent);
        btnClear.addActionListener(e -> clearForm());
        btnSearch.addActionListener(this::searchStudents);
        btnShowAll.addActionListener(e -> loadStudents());

        // -------- Сборка --------
        JPanel northPanel = new JPanel(new BorderLayout());
        northPanel.add(inputPanel, BorderLayout.NORTH);
        northPanel.add(buttonPanel, BorderLayout.CENTER);
        northPanel.add(searchPanel, BorderLayout.SOUTH);

        add(northPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        setLocationRelativeTo(null);
    }

    // ================== CRUD ==================

    private void addStudent(ActionEvent e) {
        Student student = getStudentFromForm();
        if (student == null) return;

        out.println("ADD:" + gson.toJson(student));

        try {
            String response = in.readLine();
            if (!"SUCCESS".equals(response)) {
                JOptionPane.showMessageDialog(this, "Ошибка добавления");
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Ошибка связи с сервером");
        }

        loadStudents();
        clearForm();
    }

    private void updateStudent(ActionEvent e) {
        int row = studentTable.getSelectedRow();
        if (row < 0) return;

        Student student = getStudentFromForm();
        student.setId((int) tableModel.getValueAt(row, 0));

        out.println("UPDATE:" + gson.toJson(student));

        try {
            String response = in.readLine();
            if (!"SUCCESS".equals(response)) {
                JOptionPane.showMessageDialog(this, "Ошибка обновления");
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Ошибка связи с сервером");
        }

        loadStudents();
    }

    private void deleteStudent(ActionEvent e) {
        int row = studentTable.getSelectedRow();
        if (row < 0) return;

        int id = (int) tableModel.getValueAt(row, 0);
        out.println("DELETE:" + id);

        try {
            String response = in.readLine();
            if (!"SUCCESS".equals(response)) {
                JOptionPane.showMessageDialog(this, "Ошибка удаления");
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Ошибка связи с сервером");
        }

        loadStudents();
        clearForm();
    }


    private void searchStudents(ActionEvent e) {
        String criteria = cmbSearchCriteria.getSelectedItem().toString();
        String value = txtSearch.getText().trim();

        out.println("SEARCH:" + criteria + ":" + value);

        try {
            String response = in.readLine();
            List<Student> students = gson.fromJson(
                    response,
                    new TypeToken<List<Student>>() {}.getType()
            );
            updateTable(students);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Ошибка поиска");
        }
    }

    // ================== ВСПОМОГАТЕЛЬНОЕ ==================

    private void updateTable(List<Student> students) {
        tableModel.setRowCount(0);
        for (Student s : students) {
            tableModel.addRow(new Object[]{
                    s.getId(),
                    s.getName(),
                    s.getEmail(),
                    s.getAge(),
                    s.getCourseNumber()
            });
        }
    }

    private void loadSelectedStudent() {
        int r = studentTable.getSelectedRow();
        if (r < 0) return;

        txtName.setText(tableModel.getValueAt(r, 1).toString());
        txtEmail.setText(tableModel.getValueAt(r, 2).toString());
        txtAge.setText(tableModel.getValueAt(r, 3).toString());
        txtCourseNumber.setText(tableModel.getValueAt(r, 4).toString());
    }

    private Student getStudentFromForm() {
        try {
            return new Student(
                    txtName.getText().trim(),
                    txtEmail.getText().trim(),
                    Integer.parseInt(txtAge.getText().trim()),
                    Integer.parseInt(txtCourseNumber.getText().trim())
            );
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Некорректные данные");
            return null;
        }
    }

    private void clearForm() {
        txtName.setText("");
        txtEmail.setText("");
        txtAge.setText("");
        txtCourseNumber.setText("");
        txtSearch.setText("");
        studentTable.clearSelection();
    }
}
