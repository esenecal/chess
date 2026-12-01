package websocket;

import java.io.IOException;
import java.util.Collection;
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

    // ANOTHER OPTION: do string set(connection), and just add to the set of connections. then we have one username
    // associated with as many connections as we want.
    private final ConcurrentMap<Connection, Integer> connectionMap;

    public ConnectionManager() {
        this.connectionMap = new ConcurrentHashMap<>();
    }

    public void addConn(Connection conn, Integer gameID) {
        this.connectionMap.put(conn, gameID);
    }

    public void removeConn(Connection conn) {
        this.connectionMap.remove(conn);
    }

    // These below should be updated to handle a notification server message.

    /**
     * Notify a singular user.
     */
//    public void notify(int gameID, String message) throws IOException {
//        // see PetShop connection manager.
//        for (Connection conn : connectionMap.keySet()) {
//            // if the username associated with this connection is the proper username
//            if (connectionMap.get(conn) == gameID) {
//                // send a message.
//                conn.send(message);
//            }
//        }
//    }
    public void notify(Connection conn, String message) throws IOException {
        // verify the connection exists.
        if (connectionMap.get(conn) != null) {
            conn.send(message);
        }
    }

    /**
     * Notify a group of users represented as a collection.
     */
    public void notify(Connection exception, int gameID, String message) throws IOException {
        for (Connection conn : connectionMap.keySet()) {
            // notify all connections associated with this game ID, except for an excepted user.
            // See petshop.
            if (connectionMap.get(conn) == gameID && conn != exception) {
                conn.send(message);
            }
        }
    }
}
