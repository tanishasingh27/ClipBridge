package clipbridge;

import java.util.List;

/**
 * An interface = a promise of methods.
 * ClipClient (network code) calls these methods when something arrives,
 * and ClientWindow (GUI) implements them to update the screen.
 * This keeps network code and GUI code separate.
 */
public interface ClientListener {
    void onClipReceived(Message clip);
    void onUsersChanged(List<String> users);
    void onInfo(String text);
    void onError(String text);
    void onDisconnected(String reason);
}
