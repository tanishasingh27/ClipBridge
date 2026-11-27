package clipbridge;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.net.BindException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

/**
 * First screen: enter your name and either
 *   - HOST  : start the server on this computer (and join it yourself), or
 *   - JOIN  : connect to another computer that is hosting.
 */
public class StartWindow extends JFrame {

    private final JTextField nameField = new JTextField(System.getProperty("user.name"), 18);
    private final JTextField ipField = new JTextField("localhost", 18);
    private final JTextField portField = new JTextField(String.valueOf(ClipBridge.DEFAULT_PORT), 18);
    private final JButton hostButton = ClipBridge.primaryButton("Host a Session");
    private final JButton joinButton = ClipBridge.primaryButton("Join Session");
    private final JLabel statusLabel = new JLabel(" ");

    public StartWindow() {
        super(ClipBridge.APP_NAME);
        setIconImages(ClipBridge.getIcons());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        add(ClipBridge.createHeader("Copy on one computer, paste on another"), BorderLayout.NORTH);

        // ---- form ----
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;

        addRow(form, c, 0, "Your name:", nameField);
        addRow(form, c, 1, "Server IP (for Join):", ipField);
        addRow(form, c, 2, "Port:", portField);

        JLabel hint = new JLabel("<html><small>Host = run the server here. Others then Join using the IP shown on the host.</small></html>");
        hint.setForeground(Color.GRAY);
        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        form.add(hint, c);
        add(form, BorderLayout.CENTER);

        // ---- buttons ----
        JPanel bottom = new JPanel(new BorderLayout());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 4));
        buttons.add(hostButton);
        buttons.add(joinButton);
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        statusLabel.setForeground(new Color(0xB91C1C));
        bottom.add(buttons, BorderLayout.CENTER);
        bottom.add(statusLabel, BorderLayout.SOUTH);
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        add(bottom, BorderLayout.SOUTH);

        hostButton.addActionListener(e -> hostSession());
        joinButton.addActionListener(e -> joinSession());
        getRootPane().setDefaultButton(joinButton);   // Enter key = Join

        pack();
        setResizable(false);
        setLocationRelativeTo(null);   // centre of screen
    }

    private void addRow(JPanel p, GridBagConstraints c, int row, String label, JTextField field) {
        c.gridwidth = 1;
        c.gridx = 0; c.gridy = row;
        p.add(new JLabel(label), c);
        c.gridx = 1;
        p.add(field, c);
    }

    // ------------------ input checks (error handling for invalid input) ------------------

    private String readName() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) throw new IllegalArgumentException("Please enter your name.");
        if (name.length() > 20) throw new IllegalArgumentException("Name must be at most 20 characters.");
        if (!name.matches("[A-Za-z0-9 _.-]+"))
            throw new IllegalArgumentException("Name can only have letters, numbers, space, _ . -");
        if (name.equalsIgnoreCase(Message.EVERYONE)) throw new IllegalArgumentException("That name is reserved.");
        return name;
    }

    private int readPort() {
        try {
            int port = Integer.parseInt(portField.getText().trim());
            if (port < 1024 || port > 65535) throw new NumberFormatException();
            return port;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Port must be a number between 1024 and 65535.");
        }
    }

    // ------------------ actions ------------------

    private void hostSession() {
        try {
            String name = readName();
            int port = readPort();

            ServerWindow serverWindow = new ServerWindow(port);
            ClipServer server = new ClipServer(port, serverWindow);
            server.open();                       // may throw BindException if port is busy
            serverWindow.setServer(server);
            server.start();                      // starts the accept() thread
            serverWindow.setVisible(true);

            connectInBackground(name, "127.0.0.1", port);   // host also joins as a client
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        } catch (BindException ex) {
            showError("Port " + portField.getText() + " is already in use. Is ClipBridge already hosting? Try another port.");
        } catch (IOException ex) {
            showError("Could not start server: " + ex.getMessage());
        }
    }

    private void joinSession() {
        try {
            String name = readName();
            int port = readPort();
            String ip = ipField.getText().trim();
            if (ip.isEmpty()) throw new IllegalArgumentException("Please enter the server IP address.");
            connectInBackground(name, ip, port);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        }
    }

    /**
     * Connecting can take a few seconds, so it is done on a separate thread.
     * Otherwise the window would freeze ("Not responding").
     */
    private void connectInBackground(String name, String ip, int port) {
        setBusy(true);
        statusLabel.setForeground(Color.DARK_GRAY);
        statusLabel.setText("Connecting to " + ip + ":" + port + " ...");

        ClientWindow window = new ClientWindow(name, ip, port);   // built now, shown after connecting
        ClipClient client = new ClipClient(name, window);

        new Thread(() -> {
            try {
                client.connect(ip, port);
                window.setClient(client);
                SwingUtilities.invokeLater(() -> {
                    window.setVisible(true);
                    dispose();                     // close the start screen
                });
            } catch (IOException ex) {
                String msg;
                if (ex instanceof UnknownHostException)        msg = "Unknown address: " + ip;
                else if (ex instanceof ConnectException)       msg = "No ClipBridge server is running at " + ip + ":" + port + ".";
                else if (ex instanceof SocketTimeoutException) msg = "Timed out. Check the IP, that both PCs are on the same network, and the firewall.";
                else                                           msg = "Connection failed: " + ex.getMessage();

                SwingUtilities.invokeLater(() -> {
                    window.dispose();
                    setBusy(false);
                    showError(msg);
                });
            }
        }).start();
    }

    private void setBusy(boolean busy) {
        hostButton.setEnabled(!busy);
        joinButton.setEnabled(!busy);
    }

    private void showError(String msg) {
        statusLabel.setForeground(new Color(0xB91C1C));
        statusLabel.setText(msg.length() > 70 ? "Error - see message" : msg);
        JOptionPane.showMessageDialog(this, msg, "ClipBridge", JOptionPane.ERROR_MESSAGE);
    }

    /** Lets ClientWindow re-open this screen with the same values after a failed join. */
    public void prefill(String name, String ip, int port) {
        nameField.setText(name);
        ipField.setText(ip);
        portField.setText(String.valueOf(port));
    }
}
