package websocket;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ConnectionManager {
    // See petshop manager
    // contains a map of connections and games.
    // A connection is associated with the gameID that the player is connected to.
    private final ConcurrentMap<Connection, Integer> gameMap;
//    private final ConcurrentMap<Connection, String> usernameMap;

    public ConnectionManager() {
        this.gameMap = new ConcurrentHashMap<>();
//        this.usernameMap = new ConcurrentHashMap<>();
    }

    public void addConn(Connection conn, Integer gameID) {
        this.gameMap.put(conn, gameID);
        System.out.println();
    }

    public void removeConn(Connection conn) {
        this.gameMap.remove(conn);
    }

    /**
     * Verify that the gameID provided matches the one associated with the connection.
     */
    public boolean verifyGame(Connection conn, int gameID) {
        return (gameMap.get(conn) == gameID);
    }

    public void notify(Connection conn, String message) throws IOException {
        // verify the connection exists.
        try {
            if (gameMap.get(conn) != null) {
                conn.send(message);
            }
        } catch (IOException ex) {
            throw new IOException("Error: issue notifying client.");
        }
    }

    /**
     * Notify a group of users represented as a collection.
     */
    public void notify(Connection exception, int gameID, String message) throws IOException {
        try {
            for (Connection conn : gameMap.keySet()) {
                // notify all connections associated with this game ID, except for an excepted user.
                // See petshop.
                if (gameMap.get(conn) == gameID && conn != exception) {
                    conn.send(message);
                }
            }
        } catch (IOException ex) {
            throw new IOException("Error: issue notifying other players and observers.");
        }
    }

    public void notifyAll(int gameID, String message) throws IOException {
        try {
            for (Connection conn : gameMap.keySet()) {
                // notify all connections associated with this game ID, except for an excepted user.
                // See petshop.
                if (gameMap.get(conn) == gameID) {
                    conn.send(message);
                }
            }
        } catch (IOException ex) {
            throw new IOException("Error: issue notifying other players and observers.");
        }
    }
}
