package client.websocket;

import jakarta.websocket.ContainerProvider;
import jakarta.websocket.Session;
import jakarta.websocket.WebSocketContainer;

import java.net.URI;

/**
 * Used by the server facade. Handles websocket communications.
 */
public class WebSocketCommunicator {

    // the websocket session in question.
    private final WebSocketContainer ws;
    private final Session session;

    public WebSocketCommunicator(String host, int port) throws Exception {
        // See MasteryLS WebSocket
        // create websocket URL
        URI uri = new URI("ws://" + host + ":" + port + "/ws");
        this.ws = ContainerProvider.getWebSocketContainer();
        // connect the existing session to the ws connection.
        this.session = ws.connectToServer(this, uri);
    }

    public void connectCommand() {
    }

    public void leaveCommand() {

    }

    public void moveCommand() {

    }

    public void resignCommand() {

    }
}
