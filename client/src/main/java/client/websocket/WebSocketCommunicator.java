package client.websocket;

import jakarta.websocket.*;

import java.net.URI;

/**
 * Used by the server facade. Handles websocket communications.
 */
public class WebSocketCommunicator extends Endpoint {

    // the websocket session in question.
    private final Session session;

    public WebSocketCommunicator(String host, int port) throws Exception {
        // See MasteryLS WebSocket, pet shop
        // create websocket URL
        URI uri = new URI("ws://" + host + ":" + port + "/ws");
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        // connect the existing session to the ws connection.
        this.session = container.connectToServer(this, uri);
    }

    public void connectCommand() {
    }

    public void leaveCommand() {

    }

    public void moveCommand() {

    }

    public void resignCommand() {

    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
        // see masteryLS Websocket.

    }
}
