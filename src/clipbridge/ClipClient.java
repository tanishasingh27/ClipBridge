package clipbridge;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Network side of a client: connects to the server, sends clips,
 * and runs a background thread that listens for incoming messages.
 */
public class ClipClient {

    private final String username;
    private final ClientListener listener;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private volatile boolean connected = false;

    public ClipClient(String username, ClientListener listener) {
        this.username = username;
        this.listener = listener;
    }

    /** Connects to the server. Throws IOException if the server is not reachable. */
    public void connect(String host, int port) throws IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), 5000);   // give up after 5 seconds

        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());

        connected = true;
        send(Message.join(username));

        // Background thread: keeps reading messages so the GUI never freezes
        Thread reader = new Thread(this::listen, "clip-reader");
        reader.setDaemon(true);
        reader.start();
    }

    private void listen() {
        String reason = "Connection to server lost.";
        try {
            while (connected) {
                Message msg = (Message) in.readObject();
                switch (msg.getType()) {
                    case CLIP  -> listener.onClipReceived(msg);
                    case USERS -> listener.onUsersChanged(msg.getUsers());
                    case INFO  -> listener.onInfo(msg.getText());
                    case ERROR -> listener.onError(msg.getText());
                    default    -> { }
                }
            }
        } catch (EOFException | java.net.SocketException e) {
            if (!connected) reason = "You disconnected.";
        } catch (IOException | ClassNotFoundException e) {
            reason = "Error: " + e.getMessage();
        }
        connected = false;
        listener.onDisconnected(reason);
    }

    /** Sends a clip to one user or to Message.EVERYONE. */
    public void sendClip(String receiver, String text) throws IOException {
        if (!connected) throw new IOException("Not connected to server.");
        send(Message.clip(username, receiver, text));
    }

    private synchronized void send(Message msg) throws IOException {
        out.writeObject(msg);
        out.flush();
        out.reset();
    }

    public void disconnect() {
        connected = false;
        try {
            if (socket != null) socket.close();
        } catch (IOException ignored) { }
    }

    public boolean isConnected() { return connected; }
    public String getUsername()  { return username; }
}
