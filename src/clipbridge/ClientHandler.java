package clipbridge;

import java.io.*;
import java.net.Socket;

/**
 * Lives on the SERVER. One ClientHandler thread is created for every connected client.
 * It keeps reading messages from that one client and passes them to the server.
 */
public class ClientHandler extends Thread {

    private final Socket socket;
    private final ClipServer server;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private String username;

    public ClientHandler(Socket socket, ClipServer server) {
        this.socket = socket;
        this.server = server;
        setDaemon(true);
    }

    public String getUsername() { return username; }

    @Override
    public void run() {
        try {
            // Output stream FIRST, then input stream (otherwise both sides wait forever for the header)
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in = new ObjectInputStream(socket.getInputStream());

            // 1) The first message must be JOIN with the username
            Message first = (Message) in.readObject();
            if (first.getType() != Message.Type.JOIN || first.getSender() == null || first.getSender().isBlank()) {
                send(Message.error("Invalid join request."));
                return;
            }
            username = first.getSender().trim();
            if (!server.addClient(username, this)) {
                send(Message.error("Username '" + username + "' is already in use. Pick another name."));
                username = null;     // so removeClient() below does not remove the real user
                return;
            }

            // 2) After joining, keep reading clips until the client disconnects
            while (true) {
                Message msg = (Message) in.readObject();
                if (msg.getType() == Message.Type.CLIP) {
                    server.routeClip(msg);
                }
            }
        } catch (EOFException | java.net.SocketException e) {
            // Normal: client closed the app or the connection dropped
        } catch (IOException | ClassNotFoundException e) {
            server.log("Problem with client " + username + ": " + e.getMessage());
        } finally {
            server.removeClient(username);
            close();
        }
    }

    /** synchronized: two threads must never write to the same stream at the same time. */
    public synchronized void send(Message msg) {
        try {
            out.writeObject(msg);
            out.flush();
            out.reset();   // forget old objects, so every message is sent fresh
        } catch (IOException e) {
            close();       // client is gone; its read loop will clean up
        }
    }

    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) { }
    }
}
