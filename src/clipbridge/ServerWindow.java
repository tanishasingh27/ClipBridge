package clipbridge;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Small window shown on the HOST computer.
 * Shows the IP/port to share, a live log, and who is connected.
 */
public class ServerWindow extends JFrame {

    private final JTextArea logArea = new JTextArea();
    private final DefaultListModel<String> usersModel = new DefaultListModel<>();
    private final JPanel usersPanel = new JPanel(new BorderLayout());
    private ClipServer server;

    public ServerWindow(int port) {
        super(ClipBridge.APP_NAME + " - Server");
        setIconImages(ClipBridge.getIcons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setLayout(new BorderLayout());
        add(ClipBridge.createHeader("Server is running"), BorderLayout.NORTH);

        JLabel shareLabel = new JLabel("<html>Ask others to <b>Join</b> with  IP: <b>" + ClipServer.getLocalIp()
                + "</b>   Port: <b>" + port + "</b></html>");
        shareLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        shareLabel.setBorder(BorderFactory.createEmptyBorder(10, 12, 4, 12));

        logArea.setEditable(false);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Server log"));

        usersPanel.setBorder(BorderFactory.createTitledBorder("Connected (0)"));
        usersPanel.setPreferredSize(new Dimension(170, 0));
        usersPanel.add(new JScrollPane(new JList<>(usersModel)), BorderLayout.CENTER);

        JPanel centre = new JPanel(new BorderLayout(8, 8));
        centre.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        centre.add(logScroll, BorderLayout.CENTER);
        centre.add(usersPanel, BorderLayout.EAST);

        JButton stopButton = ClipBridge.primaryButton("Stop Server");
        stopButton.addActionListener(e -> stopServer());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(stopButton);

        JPanel top = new JPanel(new BorderLayout());
        top.add(shareLabel, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout());
        body.add(top, BorderLayout.NORTH);
        body.add(centre, BorderLayout.CENTER);
        body.add(south, BorderLayout.SOUTH);
        add(body, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { stopServer(); }
        });

        setSize(640, 420);
        setLocationByPlatform(true);
    }

    public void setServer(ClipServer server) { this.server = server; }

    /** Called from server threads, so we switch to the GUI thread. */
    public void log(String text) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + time + "] " + text + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());   // auto-scroll
        });
    }

    public void updateUsers(List<String> users) {
        SwingUtilities.invokeLater(() -> {
            usersModel.clear();
            for (String u : users) usersModel.addElement(u);
            usersPanel.setBorder(BorderFactory.createTitledBorder("Connected (" + users.size() + ")"));
        });
    }

    private void stopServer() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Stop the server? All connected users will be disconnected.",
                "Stop Server", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;
        if (server != null) server.shutdown();
        dispose();
    }
}
