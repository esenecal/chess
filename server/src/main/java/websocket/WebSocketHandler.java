package websocket;

import com.google.gson.Gson;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import io.javalin.websocket.*;
import model.AuthData;
import model.GameData;
import org.eclipse.jetty.websocket.api.Session;
import org.jetbrains.annotations.NotNull;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerLoadGameMessage;
import websocket.messages.ServerMessage;
import websocket.messages.ServerNotificationMessage;

import java.util.ArrayList;
import java.util.List;

import static websocket.messages.ServerMessage.ServerMessageType.*;

/**
 * Handles the opening, communication, and closing of a websocket connection. See the WebSocketHandler in PetShop,
 * and MasteryLS "WebSocket".
 */
public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManager wsConnections;
    private final AuthDAO authDAO;
    private final GameDAO gameDAO;

    // See petshop WebSocketHandler. We have a ConnectionManager to hold all the connections.
    public WebSocketHandler(AuthDAO authDAO, GameDAO gameDAO) {
        // if no connection manager is provided, initialize our own.
        this.wsConnections = new ConnectionManager();
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    public WebSocketHandler(AuthDAO authDAO, GameDAO gameDAO, ConnectionManager connectionManager) {
        this.wsConnections = connectionManager;
        this.authDAO = authDAO;
        this.gameDAO = gameDAO;
    }

    @Override
    public void handleConnect(@NotNull WsConnectContext ctx) throws Exception {
        ctx.enableAutomaticPings();
        System.out.println("WebSocket Connected");
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext ctx) throws Exception {
        // The server receives a message from the client, which would be JSON message in the format of UserGameCommand
        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);

        // get username.
        AuthData authData = authDAO.getAuth(command.getAuthToken());
        // Add the connection. If the user is already connected, this is redundant. See PetShop WebSocketHandler
        wsConnections.addConn(new Connection(ctx.session), authData.username());

        // Check the command type. Depending on the command, call a specific command.
        switch (command.getCommandType()) {
            case CONNECT:
                connectCommand(command, ctx.session, authData.username());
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
                break;
        }
    }

    /**
     * Create a websocket connection for a player/observer
     */
    private void connectCommand(UserGameCommand command, Session session, String username) throws Exception {
        // send back a loadgame message. See Game Play Sequence Diagram, MasteryLS Phase 6.
        // get game data
        int gameID = command.getGameID();
        GameData gameData = gameDAO.getGame(gameID);
        String load_message = new Gson().toJson(new ServerLoadGameMessage(gameData.game()));
        // Send load game to message to root client.
        wsConnections.notify(new Connection(session), load_message);

        // send a notification message to all the clients in game, both players and observers.
        String message;
        ArrayList<String> notifyList = new ArrayList<>();
        if (gameData.whiteUsername().equals(username)) {
            message = username + " has joined the game as white.";
            // add the opposite team player
            notifyList.add(gameData.blackUsername());
        } else {
            message = username + " has joined the game as black.";
            notifyList.add(gameData.whiteUsername());
        }
        
        String notify_message = new Gson().toJson(new ServerNotificationMessage(message));
        wsConnections.notify(notifyList, notify_message);
    }

    @Override
    public void handleClose(@NotNull WsCloseContext ctx) throws Exception {
        System.out.println("WebSocket Closed");
    }
}
