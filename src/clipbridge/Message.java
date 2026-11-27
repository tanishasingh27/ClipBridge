package clipbridge;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * One packet that travels between client and server.
 * It is Serializable, so we can send it through a socket with ObjectOutputStream
 * and also save it to a file (history).
 */
public class Message implements Serializable {

    private static final long serialVersionUID = 1L;

    // What kind of message this is
    public enum Type {
        JOIN,    // client -> server : "my username is X"
        CLIP,    // a piece of copied text
        USERS,   // server -> client : list of online users
        INFO,    // server -> client : a notice like "Rahul joined"
        ERROR    // server -> client : something went wrong (e.g. name taken)
    }

    public static final String EVERYONE = "Everyone";

    private final Type type;
    private final String sender;
    private final String receiver;      // a username or EVERYONE
    private final String text;
    private final LocalDateTime time;
    private final List<String> users;   // only used for USERS messages

    public Message(Type type, String sender, String receiver, String text, List<String> users) {
        this.type = type;
        this.sender = sender;
        this.receiver = receiver;
        this.text = text;
        this.users = users;
        this.time = LocalDateTime.now();
    }

    // Small helper "factory" methods so the rest of the code reads nicely
    public static Message join(String name)                 { return new Message(Type.JOIN, name, null, null, null); }
    public static Message clip(String from, String to, String text) { return new Message(Type.CLIP, from, to, text, null); }
    public static Message users(List<String> list)          { return new Message(Type.USERS, "Server", null, null, list); }
    public static Message info(String text)                 { return new Message(Type.INFO, "Server", null, text, null); }
    public static Message error(String text)                { return new Message(Type.ERROR, "Server", null, text, null); }

    public Type getType()          { return type; }
    public String getSender()      { return sender; }
    public String getReceiver()    { return receiver; }
    public String getText()        { return text; }
    public LocalDateTime getTime() { return time; }
    public List<String> getUsers() { return users; }

    public String getTimeText() {
        return time.format(DateTimeFormatter.ofPattern("dd-MMM hh:mm:ss a"));
    }

    /** How a clip looks inside the history list. */
    @Override
    public String toString() {
        String preview = text.replace("\n", " ").trim();
        if (preview.length() > 60) preview = preview.substring(0, 60) + "...";
        return "[" + getTimeText() + "]  " + sender + " → " + receiver + " :  " + preview;
    }
}
