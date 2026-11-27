package clipbridge;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves and loads clip history using FILE HANDLING + SERIALIZATION.
 * File location: C:\Users\<you>\ClipBridge\history_<username>.dat
 */
public class HistoryStore {

    private static final int MAX_ITEMS = 200;   // keep the file small
    private final File file;

    public HistoryStore(String username) {
        File folder = new File(System.getProperty("user.home"), "ClipBridge");
        folder.mkdirs();                                   // create folder if missing
        String safeName = username.replaceAll("[^a-zA-Z0-9_-]", "_");
        file = new File(folder, "history_" + safeName + ".dat");
    }

    /** Reads the saved list. Returns an empty list if there is no file or it is damaged. */
    @SuppressWarnings("unchecked")
    public List<Message> load() {
        if (!file.exists()) return new ArrayList<>();
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            return (List<Message>) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            System.err.println("History file unreadable, starting fresh: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Writes the whole list (newest first) to the file.
     * try-with-resources closes the stream automatically.
     */
    public void save(List<Message> history) throws IOException {
        List<Message> toSave = new ArrayList<>(history);
        if (toSave.size() > MAX_ITEMS) {
            toSave = new ArrayList<>(toSave.subList(0, MAX_ITEMS));   // keep newest 200
        }
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject(toSave);
        }
    }

    public String getPath() { return file.getAbsolutePath(); }
}
