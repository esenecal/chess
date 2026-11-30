package websocket;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ConnectionManager {
    // See petshop manager
    // This contains a map that holds players/observers and the corresponding connection (websocket session).
    // The ordering is important. One value can have multiple keys, but only unique keys can exist.
    // Thus, as the API tests and whatnot require a user to be able to be logged in at the same time from
    // different clients (according to separate testing), we say that one user can have multiple connections.
    private final ConcurrentMap<Connection, String> connectionMap;

    public ConnectionManager() {
        this.connectionMap = new ConcurrentHashMap<>();
    }

    public void addConnection(Connection conn, String username) {
        this.connectionMap.put(conn, username);
    }

}
