package websocket;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Provides a map containing connections and corresponding clients. Provides means to interact with all clients
 *
 */
public class ConnectionManager {
    // See petshop manager
    // This contains a map that holds players/observers and the corresponding connection (websocket session).
    // The ordering is important. One value can have multiple keys, but only unique keys can exist.
    // Thus, as no one can be logged in the same account over multiple clients, this ensures there is only one unique
    // connection per username.
    // This does mean one session can have multiple usernames associated with it, but that is unlikely to happen
    // As sessions are unique to the client.
    private final ConcurrentMap<String, Connection> connectionMap;

    public ConnectionManager() {
        this.connectionMap = new ConcurrentHashMap<>();
    }

    public void addConnection(Connection conn, String username) {
    }


}
