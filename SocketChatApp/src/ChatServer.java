/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/**
 *
 * @author JANKI
 */


public class ChatServer {

    private final int port;
    private ServerSocket serverSocket;

    private final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<>();

    public ChatServer(int port) {
        this.port = port;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.println("✅ ChatServer started on port " + port);

        while (true) {
            Socket socket = serverSocket.accept();
            ClientHandler handler = new ClientHandler(socket);
            new Thread(handler).start();
        }
    }

    private void broadcast(String message) {
        for (ClientHandler ch : clients.values()) {
            ch.send(message);
        }
    }

    private void sendToUser(String username, String message) {
        ClientHandler ch = clients.get(username);
        if (ch != null) ch.send(message);
    }

    private String onlineUsers() {
        if (clients.isEmpty()) return "(none)";
        List<String> list = new ArrayList<>(clients.keySet());
        Collections.sort(list);
        return String.join(", ", list);
    }

    private class ClientHandler implements Runnable {
        private final Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private String username;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        void send(String msg) {
            if (out != null) out.println(msg);
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);

                out.println("Welcome! Enter a username:");
                username = in.readLine();
                if (username == null) return;
                username = username.trim();

                while (username.isEmpty() || clients.containsKey(username)) {
                    out.println("Username invalid or already taken. Enter another username:");
                    username = in.readLine();
                    if (username == null) return;
                    username = username.trim();
                }

                clients.put(username, this);
                out.println("✅ You are connected as: " + username);
                out.println("Commands: /users, /w <user> <msg>, /quit");
                broadcast("🔔 " + username + " joined the chat. (Online: " + clients.size() + ")");

                String line;
                while ((line = in.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty()) continue;

                    if (line.equalsIgnoreCase("/quit")) {
                        out.println("Bye!");
                        break;
                    } else if (line.equalsIgnoreCase("/users")) {
                        out.println("👥 Online users: " + onlineUsers());
                        continue;
                    } else if (line.toLowerCase().startsWith("/w ")) {
                        String[] parts = line.split("\\s+", 3);
                        if (parts.length < 3) {
                            out.println("Usage: /w <username> <message>");
                            continue;
                        }
                        String target = parts[1];
                        String msg = parts[2];

                        if (!clients.containsKey(target)) {
                            out.println("❌ User not online: " + target);
                            continue;
                        }

                        sendToUser(target, "📩 [PM from " + username + "]: " + msg);
                        out.println("📩 [PM to " + target + "]: " + msg);
                        continue;
                    }

                    broadcast("[" + username + "]: " + line);
                }

            } catch (IOException e) {
                // disconnect
            } finally {
                cleanup();
            }
        }

        private void cleanup() {
            try {
                if (username != null && clients.remove(username) != null) {
                    broadcast("🔕 " + username + " left the chat. (Online: " + clients.size() + ")");
                }
                if (socket != null && !socket.isClosed()) socket.close();
            } catch (IOException ignored) {}
        }
    }

    public static void main(String[] args) throws IOException {
        int port = 5000;
        new ChatServer(port).start();
    }
}
