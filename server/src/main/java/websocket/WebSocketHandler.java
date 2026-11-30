package websocket;

import com.google.gson.Gson;
import dataaccess.AuthDAO;
import io.javalin.websocket.*;
import model.AuthData;
import org.jetbrains.annotations.NotNull;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

/**
 * Handles the opening, communication, and closing of a websocket connection. See the WebSocketHandler in PetShop,
 * and MasteryLS "WebSocket".
 */
public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager wsConnections;
    private final AuthDAO authDAO;

    // See petshop WebSocketHandler. We have a ConnectionManager to hold all the connections.
    public WebSocketHandler(AuthDAO authDAO) {
        // if no connection manager is provided, initialize our own.
        this.wsConnections = new ConnectionManager();
        this.authDAO = authDAO;
    }

    public WebSocketHandler(AuthDAO authDAO, ConnectionManager connectionManager) {
        this.wsConnections = connectionManager;
        this.authDAO = authDAO;
    }

    @Override
    public void handleConnect(@NotNull WsConnectContext ctx) throws Exception {
        ctx.enableAutomaticPings();
        System.out.println("WebSocket Connected");
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext ctx) throws Exception {
        // We are initializing it with null just to start, so that it stops throwing an error.
        ServerMessage message = new ServerMessage(null);
        // The server receives a message from the client, which would be JSON message in the format of UserGameCommand
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);

        // get username.
        AuthData authData = authDAO.getAuth(command.getAuthToken());
        // Add the connection. If the user is already connected, this is redundant. See PetShop WebSocketHandler
        wsConnections.addConn(new Connection(ctx.session), authData.username());

        // Check the command type. Depending on the command, call a specific command.
        switch (command.getCommandType()) {
            case CONNECT:
                message = connectCommand(command);
                break;
            case MAKE_MOVE:
                ctx.send("\"MAKE_MOVE\"");
                break;
            case LEAVE:
                ctx.send("\"LEAVE\"");
                break;
            case RESIGN:
                ctx.send("\"RESIGN\"");
                break;
            default:
                // for now, just create a random message.
                message = new ServerMessage(null);
                break;
        }
        // serialize to JSON and send back.
        var messageJson = new Gson().toJson(message);
        ctx.send(messageJson);
    }

    /**
     * Create a websocket connection for a player/observer
     */
    private ServerMessage connectCommand(UserGameCommand command) {
        // send back a loadgame message. See Game Play Sequence Diagram, MasteryLS Phase 6.
        // send load game to root client.
        // send a notification message to all the clients in game, both players and observers.
        return new ServerMessage(null);
    }

    @Override
    public void handleClose(@NotNull WsCloseContext ctx) throws Exception {
        System.out.println("WebSocket Closed");
    }
}
