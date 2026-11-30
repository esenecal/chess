package websocket;

import org.eclipse.jetty.websocket.api.Session;

import java.io.IOException;

/**
 * Holds a websocket session and the functionality to send something through that connection.
 *
 * @param session
 */
public record Connection(Session session) {
    // See petshop SessionConnection, which is practically identical.

    // A session is essentially an open websocket connection.
    // See https://javadoc.jetty.org/jetty-12/org/eclipse/jetty/websocket/api/Session.html

    /**
     * Determine if websocket connection is open.
     *
     * @return true if open.
     */
    public boolean isOpen() {
        return session.isOpen();
    }

    /**
     * Send a message to a client over a websocket connection.
     */
    public void send(String msg) throws IOException {
        // synchronized locks session, ensuring that only one thread can use this session.
        // this ensures that various requests made on the session will not cause any issues.
        // See MasteryLS Concurrency
        synchronized (session) {
            // getRemote returns a RemoteEndpoint, or, an endpoint for the websocket connection.
            // Now we can manipulate things on the websocket connection.
            // sendString, for instance, will send a string over the connection.
            // see https://javadoc.jetty.org/jetty-12/org/eclipse/jetty/ee8/websocket/api/RemoteEndpoint.html
            session.getRemote().sendString(msg);
        }
    }
}
