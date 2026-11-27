package clipbridge;

import java.io.IOException;
import java.net.*;
import java.util.*;

/*
 * The central server. Every client connects here.
 * The server only RELAYS clips: it receives a clip from one client
 * and forwards it to everyone (or to one chosen user).
 *
 * Runs on its own thread so the GUI does not freeze while waiting for clients.
 */
public class ClipServer extends Thread {

    private final int port;
    private final ServerWindow window;            // may be null (e.g. when testing without GUI)
    private ServerSocket serverSocket;
    private volatile boolean running = true;

    // username -> handler of that client  (Collection + quick lookup by name)
    private final Map<String, ClientHandler> clients = new LinkedHashMap<>();

    public ClipServer(int port, ServerWindow window) {
        this.port = port;
        this.window = window;
        setDaemon(true);   // thread dies automatically when the app closes
    }

    /** Opens the port. Called BEFORE start() so we can show an error if the port is busy. */
    public void open() throws IOException {
        serverSocket = new ServerSocket(port);
        log("Server started on port " + port + "  |  Your IP: " + getLocalIp());
    }

    /** Thread body: keep accepting new clients forever. */
    @Override
    public void run() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();           // waits here until someone connects
                log("New connection from " + socket.getInetAddress().getHostAddress());
                new ClientHandler(socket, this).start();          // one thread per client
            } catch (IOException e) {
                if (running) log("Error accepting client: " + e.getMessage());
            }
        }
    }

    // ---------------- methods used by ClientHandler ----------------
    // "synchronized" = only one thread at a time can run these, so the map is never corrupted.

    /** Returns false if the name is already taken. */
    public synchronized boolean addClient(String name, ClientHandler handler) {
        if (clients.containsKey(name.toLowerCase())) return false;
        clients.put(name.toLowerCase(), handler);
        log(name + " joined. Online: " + clients.size());
        broadcast(Message.info(name + " joined"), null);
        sendUserList();
        return true;
    }

    public synchronized void removeClient(String name) {
        if (name == null || clients.remove(name.toLowerCase()) == null) return;
        log(name + " left. Online: " + clients.size());
        broadcast(Message.info(name + " left"), null);
        sendUserList();
    }

    /** Forward a clip to its receiver, or to everybody except the sender. */
    public synchronized void routeClip(Message clip) {
        String to = clip.getReceiver();
        if (Message.EVERYONE.equals(to)) {
            broadcast(clip, clip.getSender());
            log(clip.getSender() + " sent a clip to everyone (" + clip.getText().length() + " chars)");
        } else {
            ClientHandler target = clients.get(to.toLowerCase());
            if (target != null) {
                target.send(clip);
                log(clip.getSender() + " sent a clip to " + to);
            } else {
                ClientHandler sender = clients.get(clip.getSender().toLowerCase());
                if (sender != null) sender.send(Message.error(to + " is not online anymore."));
            }
        }
    }

    /** Send a message to all clients, optionally skipping one (the sender). */
    private void broadcast(Message msg, String except) {
        for (ClientHandler h : clients.values()) {
            if (except == null || !h.getUsername().equalsIgnoreCase(except)) {
                h.send(msg);
            }
        }
    }

    private void sendUserList() {
        List<String> names = new ArrayList<>();
        for (ClientHandler h : clients.values()) names.add(h.getUsername());
        broadcast(Message.users(names), null);
        if (window != null) window.updateUsers(names);
    }

    public void shutdown() {
        running = false;
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) { }
        synchronized (this) {
            for (ClientHandler h : new ArrayList<>(clients.values())) h.close();
            clients.clear();
        }
        log("Server stopped.");
    }

    public void log(String text) {
        if (window != null) window.log(text);
        else System.out.println("[SERVER] " + text);
    }

    /**
     * Finds this computer's LAN IP address(es), e.g. 192.168.1.5,
     * so the other computers know where to connect.
     */
    public static String getLocalIp() {
        List<String> ips = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (addr instanceof Inet4Address) ips.add(addr.getHostAddress());
                }
            }
        } catch (SocketException ignored) { }
        return ips.isEmpty() ? "127.0.0.1" : String.join(", ", ips);
    }
}
