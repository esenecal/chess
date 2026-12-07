package client.websocket;

import chess.ChessGame;
import chess.ChessMove;
import client.ServerFacade;
import com.google.gson.Gson;
import exceptions.BadRequestException;
import jakarta.websocket.*;
import model.GameData;
import websocket.commands.UserGameCommand;
import websocket.commands.UserMakeMoveCommand;
import websocket.messages.ServerErrorMessage;
import websocket.messages.ServerLoadGameMessage;
import websocket.messages.ServerMessage;
import websocket.messages.ServerNotificationMessage;

import java.net.URI;
import java.nio.channels.ClosedChannelException;

import static ui.ClientView.*;

/**
 * Used by the server facade. Handles websocket communications.
 */
public class WebSocketCommunicator extends Endpoint {

    // the websocket session in question.
    private final Session session;
    private final ServerFacade facade;

    public WebSocketCommunicator(String host, int port, ServerFacade facade) throws Exception {
        // See MasteryLS WebSocket, pet shop
        // create websocket URL
        URI uri = new URI("ws://" + host + ":" + port + "/ws");
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        // connect the existing session to the ws connection.
        this.session = container.connectToServer(this, uri);
        // See petshop, WebSocketFacade as well as MasteryLS WebSocket
        this.session.addMessageHandler(String.class, this::handleMessage);
        this.facade = facade;
    }

    private void handleMessage(String msg) {
        // Deserialize message into a server message.
        ServerMessage serverMessage = new Gson().fromJson(msg, ServerMessage.class);
        if (serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION) {
            var m = new Gson().fromJson(msg, ServerNotificationMessage.class);
            displayText(m.getMessage(), true);
        }
        if (serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME) {
            var m = new Gson().fromJson(msg, ServerLoadGameMessage.class);
            // pass the game up to the logic layer.
            facade.getLogic().retrieveGameData(m.getGame());
            // display it.
            loadGame(m.getGame().game(), facade.getLogic().getCurrentTeam());
        }
        if (serverMessage.getServerMessageType() == ServerMessage.ServerMessageType.ERROR) {
            var m = new Gson().fromJson(msg, ServerErrorMessage.class);
            displayError(m.getErrorMessage());
        }
    }

    public void connectCommand(int gameID, String authToken) throws Exception {
        isOpen();
        // send a connect command.
        UserGameCommand ugc = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID);
        // serialize into json.
        String msg = new Gson().toJson(ugc);
        this.session.getBasicRemote().sendText(msg);
    }

    public void leaveCommand(int gameID, String authToken) throws Exception {
        isOpen();
        UserGameCommand ugc = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID);
        String msg = new Gson().toJson(ugc);
        this.session.getBasicRemote().sendText(msg);
    }

    public void moveCommand(int gameID, String authToken, ChessMove move) throws Exception {
        isOpen();
        // serialize.
        UserMakeMoveCommand ugc = new UserMakeMoveCommand(authToken, gameID, move);
        String msg = new Gson().toJson(ugc);
        this.session.getBasicRemote().sendText(msg);
    }

    public void resignCommand(int gameID, String authToken) throws Exception {
        isOpen();
        UserGameCommand ugc = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID);
        String msg = new Gson().toJson(ugc);
        this.session.getBasicRemote().sendText(msg);
    }

    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
        // see masteryLS Websocket.
    }

    public void isOpen() throws BadRequestException {
        if (!this.session.isOpen()) {
            throw new BadRequestException("Error: communication channel is not open. Try again later.");
        }
    }
}
