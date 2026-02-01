package studentmanagementsystem.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import studentmanagementsystem.database.DatabaseConnection;

public class Server {
    private static final int PORT = 8888;
    private ServerSocket serverSocket;
    private boolean running;

    public void start() {
        try {
            serverSocket = new ServerSocket(PORT);
            running = true;
            System.out.println("Сервер запущен на порту " + PORT);

            while (running) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Новое подключение: " + clientSocket.getInetAddress());

                // Обработка клиента в отдельном потоке
                ClientHandler clientHandler = new ClientHandler(clientSocket);
                new Thread(clientHandler).start();
            }
        } catch (IOException e) {
            System.err.println("Ошибка сервера: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        // Инициализация базы данных
        DatabaseConnection.initDatabase();

        // Запуск сервера
        Server server = new Server();
        server.start();
    }
}