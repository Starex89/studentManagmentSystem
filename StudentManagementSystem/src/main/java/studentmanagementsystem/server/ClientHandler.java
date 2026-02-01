package studentmanagementsystem.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.List;
import com.google.gson.Gson;
import studentmanagementsystem.database.DatabaseConnection;
import studentmanagementsystem.models.Student;

public class ClientHandler implements Runnable {
    private final Socket clientSocket;
    private PrintWriter out;
    private final Gson gson;

    public ClientHandler(Socket socket) {
        this.clientSocket = socket;
        this.gson = new Gson();
    }

    @Override
    public void run() {
        try {
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                System.out.println("Получено: " + inputLine);
                handleRequest(inputLine);
            }
        } catch (IOException e) {
            System.err.println("Ошибка обработки клиента: " + e.getMessage());
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                System.err.println("Ошибка закрытия сокета: " + e.getMessage());
            }
        }
    }

    private void handleRequest(String request) {
        String[] parts = request.split(":", 2);
        String command = parts[0];
        String data = parts.length > 1 ? parts[1] : "";

        switch (command) {
            case "GET_ALL":
                List<Student> students = DatabaseConnection.getAllStudents();
                out.println(gson.toJson(students));
                break;

            case "ADD":
                Student newStudent = gson.fromJson(data, Student.class);
                boolean added = DatabaseConnection.addStudent(newStudent);
                out.println(added ? "SUCCESS" : "ERROR");
                break;

            case "UPDATE":
                Student updateStudent = gson.fromJson(data, Student.class);
                boolean updated = DatabaseConnection.updateStudent(updateStudent);
                out.println(updated ? "SUCCESS" : "ERROR");
                break;

            case "DELETE":
                int id = Integer.parseInt(data);
                boolean deleted = DatabaseConnection.deleteStudent(id);
                out.println(deleted ? "SUCCESS" : "ERROR");
                break;

            case "SEARCH":
                String[] searchParts = data.split(":", 2);
                String criteria = searchParts[0];
                String value = searchParts[1];
                List<Student> searchResults = DatabaseConnection.searchStudents(criteria, value);
                out.println(gson.toJson(searchResults));
                break;

            default:
                out.println("ERROR: Unknown command");
        }
    }
}