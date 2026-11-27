package clipbridge;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Entry point of the application (has the main method)
 * + a few shared things used by all windows: app name, colours, logo, header.
 */
public class ClipBridge {

    public static final String APP_NAME = "ClipBridge";
    public static final int DEFAULT_PORT = 5050;
    public static final Color ACCENT = new Color(0x0F766E);       // teal
    public static final Color ACCENT_DARK = new Color(0x134E4A);

    private static Image logo;

    public static void main(String[] args) {
        // Use the normal Windows look so the app feels native
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) { }

        // All Swing work must happen on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> new StartWindow().setVisible(true));
    }

    /** Loads logo.png from inside the jar (only once). */
    public static Image getLogo() {
        if (logo == null) {
            try {
                java.net.URL url = ClipBridge.class.getResource("/clipbridge/logo.png");
                logo = (url != null) ? ImageIO.read(url)                          // inside the jar / exe
                                     : ImageIO.read(new java.io.File("resources/logo.png")); // running from IDE
            } catch (Exception e) {
                System.err.println("Logo not found: " + e.getMessage());   // app still works without it
            }
        }
        return logo;
    }

    /** Icon in several sizes for the title bar and taskbar. */
    public static List<Image> getIcons() {
        List<Image> icons = new ArrayList<>();
        Image img = getLogo();
        if (img != null) {
            for (int size : new int[]{16, 24, 32, 48, 64, 128}) {
                icons.add(img.getScaledInstance(size, size, Image.SCALE_SMOOTH));
            }
        }
        return icons;
    }

    /** The coloured top bar with logo, app name and a subtitle (used by every window). */
    public static JPanel createHeader(String subtitle) {
        JPanel header = new JPanel(new BorderLayout(12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, ACCENT, getWidth(), 0, ACCENT_DARK));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        header.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        Image img = getLogo();
        if (img != null) {
            header.add(new JLabel(new ImageIcon(img.getScaledInstance(44, 44, Image.SCALE_SMOOTH))), BorderLayout.WEST);
        }

        JLabel title = new JLabel(APP_NAME);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(Color.WHITE);

        JLabel sub = new JLabel(subtitle);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(new Color(0xCCFBF1));

        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(title);
        text.add(sub);
        header.add(text, BorderLayout.CENTER);
        return header;
    }

    /** Makes a normal button look like the main (coloured) action. */
    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);   // needed so Windows look-and-feel shows our colour
        b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        return b;
    }
}
