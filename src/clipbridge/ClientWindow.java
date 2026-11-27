package clipbridge;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * Main window for a connected user.
 * Left-top: write/send text.  Right-top: last received text.
 * Middle: history.  Right side: online users.  Bottom: status bar.
 *
 * Implements ClientListener, so ClipClient can tell us when something arrives.
 */
public class ClientWindow extends JFrame implements ClientListener {

    private static final int MAX_CHARS = 50_000;   // limit one clip to ~50 KB of text

    private final String username;
    private final String serverIp;
    private final int port;
    private final HistoryStore store;
    private ClipClient client;
    private boolean joined = false;    // becomes true when the server accepts us
    private boolean closing = false;   // true when the user closes the window
    private String joinError;

    // ---- GUI parts ----
    private final JTextArea sendArea = new JTextArea(7, 28);
    private final JTextArea receivedArea = new JTextArea(7, 28);
    private final JLabel receivedFromLabel = new JLabel("Nothing received yet");
    private final JComboBox<String> receiverBox = new JComboBox<>();
    private final JCheckBox autoCopyBox = new JCheckBox("Auto-copy to my clipboard", true);
    private final DefaultListModel<Message> historyModel = new DefaultListModel<>();
    private final JList<Message> historyList = new JList<>(historyModel);
    private final DefaultListModel<String> usersModel = new DefaultListModel<>();
    private final JPanel usersPanel = new JPanel(new BorderLayout());
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton sendButton = ClipBridge.primaryButton("Send Text");
    private final JButton sendClipboardButton = ClipBridge.primaryButton("Send My Clipboard  (one click)");
    private TrayIcon trayIcon;

    public ClientWindow(String username, String serverIp, int port) {
        super(ClipBridge.APP_NAME + " - " + username);
        this.username = username;
        this.serverIp = serverIp;
        this.port = port;
        this.store = new HistoryStore(username);

        setIconImages(ClipBridge.getIcons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setLayout(new BorderLayout());
        add(ClipBridge.createHeader("Signed in as " + username + "   •   Server " + serverIp + ":" + port),
                BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));

        JPanel top = new JPanel(new GridLayout(1, 2, 10, 0));
        top.add(buildSendPanel());
        top.add(buildReceivedPanel());

        JPanel centre = new JPanel(new BorderLayout(10, 10));
        centre.add(top, BorderLayout.NORTH);
        centre.add(buildHistoryPanel(), BorderLayout.CENTER);

        main.add(centre, BorderLayout.CENTER);
        main.add(buildUsersPanel(), BorderLayout.EAST);
        add(main, BorderLayout.CENTER);

        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 12, 6, 12));
        add(statusLabel, BorderLayout.SOUTH);

        // Load old history from file
        for (Message m : store.load()) historyModel.addElement(m);

        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e)  { setupTray(); }
            @Override public void windowClosing(WindowEvent e) { closeWindow(); }
        });

        setSize(1000, 640);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(null);
        setStatus("Connected. History file: " + store.getPath(), false);
    }

    public void setClient(ClipClient client) { this.client = client; }

    // =====================================================================
    //  Building the panels
    // =====================================================================

    private JPanel buildSendPanel() {
        JPanel p = titled("Send");
        sendArea.setLineWrap(true);
        sendArea.setWrapStyleWord(true);
        sendArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        p.add(new JScrollPane(sendArea), BorderLayout.CENTER);

        receiverBox.addItem(Message.EVERYONE);
        JPanel toRow = new JPanel(new BorderLayout(6, 0));
        toRow.add(new JLabel("Send to:"), BorderLayout.WEST);
        toRow.add(receiverBox, BorderLayout.CENTER);

        JButton pasteButton = new JButton("Paste from Clipboard");
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
        buttons.add(pasteButton);
        buttons.add(sendButton);

        JPanel south = new JPanel(new GridLayout(3, 1, 0, 6));
        south.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        south.add(toRow);
        south.add(buttons);
        south.add(sendClipboardButton);   // one-click: send whatever I copied (Ctrl+C)
        p.add(south, BorderLayout.SOUTH);

        pasteButton.addActionListener(e -> pasteFromClipboard());
        sendButton.addActionListener(e -> sendText(sendArea.getText()));
        sendClipboardButton.addActionListener(e -> sendClipboard());
        return p;
    }

    private JPanel buildReceivedPanel() {
        JPanel p = titled("Received");
        receivedFromLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        receivedArea.setEditable(false);
        receivedArea.setLineWrap(true);
        receivedArea.setWrapStyleWord(true);
        receivedArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        receivedArea.setBackground(new Color(0xF0FDFA));

        JButton copyButton = new JButton("Copy to Clipboard");
        copyButton.addActionListener(e -> {
            if (!receivedArea.getText().isEmpty()) {
                copyToClipboard(receivedArea.getText());
                setStatus("Copied. Press Ctrl+V anywhere to paste.", false);
            }
        });

        JPanel south = new JPanel(new BorderLayout());
        south.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        south.add(autoCopyBox, BorderLayout.WEST);
        south.add(copyButton, BorderLayout.EAST);

        p.add(receivedFromLabel, BorderLayout.NORTH);
        p.add(new JScrollPane(receivedArea), BorderLayout.CENTER);
        p.add(south, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildHistoryPanel() {
        JPanel p = titled("History  (double-click an item to copy it)");
        historyList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        historyList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Colour my own sent clips differently from received ones
        historyList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                Message m = (Message) value;
                boolean mine = m.getSender().equalsIgnoreCase(username);
                setText((mine ? "SENT      " : "RECEIVED  ") + m);
                if (!selected) setForeground(mine ? ClipBridge.ACCENT : Color.BLACK);
                return this;
            }
        });

        historyList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) copySelectedHistory();
            }
        });

        JButton copyButton = new JButton("Copy Selected");
        JButton clearButton = new JButton("Clear History");
        copyButton.addActionListener(e -> copySelectedHistory());
        clearButton.addActionListener(e -> clearHistory());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        buttons.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        buttons.add(copyButton);
        buttons.add(clearButton);

        p.add(new JScrollPane(historyList), BorderLayout.CENTER);
        p.add(buttons, BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildUsersPanel() {
        usersPanel.setBorder(BorderFactory.createTitledBorder("Online (0)"));
        usersPanel.setPreferredSize(new Dimension(180, 0));
        JList<String> list = new JList<>(usersModel);
        list.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        usersPanel.add(new JScrollPane(list), BorderLayout.CENTER);
        return usersPanel;
    }

    private JPanel titled(String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(title),
                BorderFactory.createEmptyBorder(4, 6, 6, 6)));
        return p;
    }

    // =====================================================================
    //  Button actions
    // =====================================================================

    private void sendText(String text) {
        if (text == null || text.isBlank()) {
            setStatus("Nothing to send - the text box is empty.", true);
            return;
        }
        if (text.length() > MAX_CHARS) {
            setStatus("Text is too long (" + text.length() + " chars). Limit is " + MAX_CHARS + ".", true);
            return;
        }
        String receiver = (String) receiverBox.getSelectedItem();
        try {
            client.sendClip(receiver, text);
            addToHistory(Message.clip(username, receiver, text));
            setStatus("Sent to " + receiver + " (" + text.length() + " characters).", false);
        } catch (IOException e) {
            setStatus("Send failed: " + e.getMessage(), true);
            JOptionPane.showMessageDialog(this, "Could not send: " + e.getMessage(),
                    "Send failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void sendClipboard() {
        String text = readClipboard();
        if (text == null) {
            setStatus("Your clipboard has no text. Copy some text first (Ctrl+C).", true);
            return;
        }
        sendArea.setText(text);
        sendText(text);
    }

    private void pasteFromClipboard() {
        String text = readClipboard();
        if (text == null) setStatus("Your clipboard has no text.", true);
        else sendArea.setText(text);
    }

    private void copySelectedHistory() {
        Message m = historyList.getSelectedValue();
        if (m == null) {
            setStatus("Select an item in the history first.", true);
            return;
        }
        copyToClipboard(m.getText());
        setStatus("Copied from history. Press Ctrl+V to paste.", false);
    }

    private void clearHistory() {
        int choice = JOptionPane.showConfirmDialog(this, "Delete all history?", "Clear History",
                JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            historyModel.clear();
            saveHistory();
            setStatus("History cleared.", false);
        }
    }

    private void addToHistory(Message m) {
        historyModel.add(0, m);   // newest on top
        saveHistory();
    }

    private void saveHistory() {
        try {
            store.save(Collections.list(historyModel.elements()));
        } catch (IOException e) {
            setStatus("Could not save history: " + e.getMessage(), true);
        }
    }

    // =====================================================================
    //  Clipboard integration (java.awt.datatransfer)
    // =====================================================================

    private void copyToClipboard(String text) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        } catch (IllegalStateException e) {
            setStatus("Clipboard is busy, please try again.", true);
        }
    }

    /** Returns clipboard text, or null if the clipboard has no text (e.g. an image). */
    private String readClipboard() {
        try {
            Clipboard cb = Toolkit.getDefaultToolkit().getSystemClipboard();
            if (cb.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
                return (String) cb.getData(DataFlavor.stringFlavor);
            }
        } catch (UnsupportedFlavorException | IOException | IllegalStateException e) {
            setStatus("Could not read clipboard: " + e.getMessage(), true);
        }
        return null;
    }

    // =====================================================================
    //  Notifications
    // =====================================================================

    private void setupTray() {
        if (!SystemTray.isSupported() || ClipBridge.getLogo() == null) return;
        try {
            trayIcon = new TrayIcon(ClipBridge.getLogo(), "ClipBridge - " + username);
            trayIcon.setImageAutoSize(true);
            trayIcon.addActionListener(e -> { setState(NORMAL); toFront(); });
            SystemTray.getSystemTray().add(trayIcon);
        } catch (AWTException e) {
            trayIcon = null;   // no tray: we still show notifications in the status bar
        }
    }

    private void notifyUser(String title, String text) {
        Toolkit.getDefaultToolkit().beep();
        if (trayIcon != null) trayIcon.displayMessage(title, text, TrayIcon.MessageType.INFO);
        setStatus(title, false);
    }

    private void setStatus(String text, boolean isError) {
        statusLabel.setForeground(isError ? new Color(0xB91C1C) : new Color(0x065F46));
        statusLabel.setText(text);
    }

    // =====================================================================
    //  ClientListener methods - called from the NETWORK thread.
    //  Swing is not thread-safe, so we hand the work to the GUI thread with invokeLater.
    // =====================================================================

    @Override
    public void onClipReceived(Message clip) {
        SwingUtilities.invokeLater(() -> {
            receivedArea.setText(clip.getText());
            receivedArea.setCaretPosition(0);
            String to = Message.EVERYONE.equals(clip.getReceiver()) ? " (to everyone)" : " (private)";
            receivedFromLabel.setText("From " + clip.getSender() + to + " at " + clip.getTimeText());
            if (autoCopyBox.isSelected()) copyToClipboard(clip.getText());
            addToHistory(clip);

            String preview = clip.getText().length() > 80 ? clip.getText().substring(0, 80) + "..." : clip.getText();
            notifyUser("New clip from " + clip.getSender()
                    + (autoCopyBox.isSelected() ? " - copied to clipboard" : ""), preview);
        });
    }

    @Override
    public void onUsersChanged(List<String> users) {
        SwingUtilities.invokeLater(() -> {
            joined = true;
            usersModel.clear();
            Object selected = receiverBox.getSelectedItem();
            receiverBox.removeAllItems();
            receiverBox.addItem(Message.EVERYONE);
            for (String u : users) {
                if (u.equalsIgnoreCase(username)) {
                    usersModel.addElement(u + "  (you)");
                } else {
                    usersModel.addElement(u);
                    receiverBox.addItem(u);
                }
            }
            receiverBox.setSelectedItem(selected);   // keep old choice if that user is still online
            if (receiverBox.getSelectedItem() == null) receiverBox.setSelectedIndex(0);
            usersPanel.setBorder(BorderFactory.createTitledBorder("Online (" + users.size() + ")"));
        });
    }

    @Override
    public void onInfo(String text) {
        SwingUtilities.invokeLater(() -> setStatus(text, false));
    }

    @Override
    public void onError(String text) {
        SwingUtilities.invokeLater(() -> {
            if (!joined) {
                joinError = text;   // shown after the server closes the connection
            } else {
                setStatus(text, true);
                JOptionPane.showMessageDialog(this, text, "ClipBridge", JOptionPane.WARNING_MESSAGE);
            }
        });
    }

    @Override
    public void onDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
            if (closing) return;
            if (!joined) {
                // Server rejected us (e.g. name already used) -> go back to the start screen
                closeWindow();
                StartWindow start = new StartWindow();
                start.prefill(username, serverIp, port);
                start.setVisible(true);
                JOptionPane.showMessageDialog(start, joinError != null ? joinError : reason,
                        "Could not join", JOptionPane.ERROR_MESSAGE);
                return;
            }
            sendButton.setEnabled(false);
            sendClipboardButton.setEnabled(false);
            usersModel.clear();
            setStatus("Disconnected: " + reason + "  (History is still available.)", true);
            JOptionPane.showMessageDialog(this, "Disconnected from server.\n" + reason,
                    "ClipBridge", JOptionPane.WARNING_MESSAGE);
        });
    }

    private void closeWindow() {
        closing = true;
        if (client != null) client.disconnect();
        if (trayIcon != null) SystemTray.getSystemTray().remove(trayIcon);
        dispose();
    }
}
