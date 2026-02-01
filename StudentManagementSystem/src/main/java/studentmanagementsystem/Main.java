package studentmanagementsystem;

import javax.swing.SwingUtilities;

import studentmanagementsystem.database.DatabaseConnection;
import studentmanagementsystem.ui.StudentForm;

public class Main {
    public static void main(String[] args) {
        DatabaseConnection.initDatabase();

        SwingUtilities.invokeLater(() -> {
            StudentForm form = new StudentForm();
            form.setVisible(true);
        });
    }
}
