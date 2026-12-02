package websocket;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ConnectionManager {
    // See petshop manager
    // contains a map of connections and games.
    // A connection is associated with the gameID that the player is connected to.
    private final ConcurrentMap<Connection, Integer> gameMap;
    private final ConcurrentMap<String, Connection> usernameMap;

    public ConnectionManager() {
        this.gameMap = new ConcurrentHashMap<>();
        this.usernameMap = new ConcurrentHashMap<>();
    }

    public void addConn(Connection conn, String username, Integer gameID) {
        // if there is already a conn-game connection associated with this username, remove it.
        Connection existingConnection = usernameMap.get(username);
        if (existingConnection != null && gameMap.get(existingConnection) != null) {
            // removes the existing conn-game connection associated with this username.
            gameMap.remove(usernameMap.get(username));
        }
        // update.
        usernameMap.put(username, conn);
        gameMap.put(conn, gameID);
    }

    public void removeConn(Connection conn) {
        gameMap.remove(conn);
        // remove all other associated connections
        for (String username : usernameMap.keySet()) {
            if (usernameMap.get(username) == conn) {
                usernameMap.remove(username);
            }
        }
    }

    /**
     * Verify that the gameID provided matches the one associated with the connection.
     */
    public boolean verifyGame(Connection conn, int gameID) {
        return (gameMap.get(conn) == gameID);
    }

    public void notify(String username, String message) throws IOException {
        // verify the connection exists.
        Connection conn = usernameMap.get(username);
        try {
            if (conn != null) {
                conn.send(message);
            }
        } catch (IOException ex) {
            throw new IOException("Error: issue notifying client.");
        }
    }

    public void notify(Connection conn, String message) throws IOException {
        // verify the connection exists.
        try {
            if (conn != null) {
                conn.send(message);
            }
        } catch (IOException ex) {
            throw new IOException("Error: issue notifying client.");
        }
    }

    /**
     * Notify a group of users represented as a collection.
     */
    public void notify(String username, int gameID, String message) throws IOException {
        Connection exception = usernameMap.get(username);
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
                // notify all connections associated with this game ID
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
