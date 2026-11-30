package websocket;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ConnectionManager {
    // See petshop manager
    // This contains a map that holds players/observers and the corresponding connection (websocket session).
    // The ordering is important. One value can have multiple keys, but only unique keys can exist.
    // Thus, as the API tests and whatnot require a user to be able to be logged in at the same time from
    // different clients (according to separate testing I conducted),
    // we say that one user can have multiple connections.

    // the issue is that we will need to iterate through the connectionMap to find connections corresponding to
    // authTokens, but that is what it is at this moment.
    private final ConcurrentMap<Connection, String> connectionMap;

    public ConnectionManager() {
        this.connectionMap = new ConcurrentHashMap<>();
    }

    public void addConn(Connection conn, String username) {
        this.connectionMap.put(conn, username);
    }

    public void removeConn(Connection conn) {
        this.connectionMap.remove(conn);
    }

}
