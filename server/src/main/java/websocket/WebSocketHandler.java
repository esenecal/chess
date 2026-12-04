package websocket;

import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;
import com.google.gson.Gson;
import dataaccess.AuthDAO;
import dataaccess.DataAccessException;
import dataaccess.GameDAO;
import io.javalin.websocket.*;
import model.AuthData;
import model.GameData;
import org.jetbrains.annotations.NotNull;
import websocket.commands.UserGameCommand;
import websocket.commands.UserMakeMoveCommand;
import websocket.exceptions.InvalidCommandException;
import websocket.exceptions.WrongTurnException;
import websocket.messages.ServerErrorMessage;
import websocket.messages.ServerLoadGameMessage;
import websocket.messages.ServerNotificationMessage;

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

    @Override
    public void handleConnect(@NotNull WsConnectContext ctx) throws Exception {
        ctx.enableAutomaticPings();
        System.out.println("WebSocket Connected");
    }

    @Override
    public void handleMessage(@NotNull WsMessageContext ctx) throws Exception {
        // The server receives a message from the client, which would be JSON message in the format of UserGameCommand

        UserGameCommand command = new Gson().fromJson(ctx.message(), UserGameCommand.class);
        Connection conn = new Connection(ctx.session);

        try {
            AuthData authData = authDAO.getAuth(command.getAuthToken());
            if (authData == null) {
                throw new DataAccessException("Error: Invalid authorization.");
            }
            String username = authData.username();
            // Add the connection. If the user is already connected, this is redundant. See PetShop WebSocketHandler
            // provide a dummy gameID just to get the connection added.
            wsConnections.addConn(conn, username, command.getGameID());

            // Check the command type. Depending on the command, call a specific command.
            switch (command.getCommandType()) {
                case CONNECT:
                    connectCommand(command, conn, authData.username());
                    break;
                case MAKE_MOVE:
                    var moveCommand = new Gson().fromJson(ctx.message(), UserMakeMoveCommand.class);
                    makeMoveCommand(moveCommand, conn, username);
                    break;
                case LEAVE:
                    leaveCommand(command, conn, username);
                    break;
                case RESIGN:
                    resignCommand(command, conn, username);
                    break;
                default:
                    break;
            }
        } catch (Exception ex) {
            String errorMessage = new Gson().toJson(new ServerErrorMessage(ex.getMessage()));
            wsConnections.notify(conn, errorMessage);
        }
    }

    /**
     * Create a websocket connection for a player/observer
     */
    private void connectCommand(UserGameCommand command, Connection conn, String username) throws Exception {
        // send back a loadgame message. See Game Play Sequence Diagram, MasteryLS Phase 6.
        // get game data
        int gameID = command.getGameID();
        // update the gameID. We are now connected to a game.
        GameData gameData = gameDAO.getGame(gameID);

        if (gameData == null) {
            throw new DataAccessException("Error: invalid gameID.");
        }

        String message;
        ChessGame.TeamColor team;
        if (gameData.whiteUsername() != null && gameData.whiteUsername().equals(username)) {
            message = username + " has joined the game as white.";
            team = ChessGame.TeamColor.WHITE;   // set team for comms to client.
        } else if (gameData.blackUsername() != null && gameData.blackUsername().equals(username)) {
            message = username + " has joined the game as black.";
            team = ChessGame.TeamColor.BLACK;
        } else {
            message = username + " has joined the game as an observer";
            team = null;
        }


        String loadMessage = new Gson().toJson(new ServerLoadGameMessage(gameData, team));
        // Send load game to message to root client.
        wsConnections.notify(username, loadMessage);

        // send a notification message to all the clients in game, both players and observers.

        String notifyMessage = new Gson().toJson(new ServerNotificationMessage(message));
        wsConnections.notify(username, gameID, notifyMessage);
    }

    private void makeMoveCommand(UserMakeMoveCommand command, Connection conn, String username) throws Exception {
        // get the game. Verify that we have the right one.
        int gameID = command.getGameID();
        if (!wsConnections.verifyGame(conn, gameID)) {
            throw new InvalidCommandException("Error: User is attempting to move in a game they are not connected to.");
        }

        GameData gameData = gameDAO.getGame(gameID);

        if (gameData.game().getGameOver()) {
            throw new Exception("Error: Game is over.");
        }

        ChessGame.TeamColor currentTeam;
        ChessGame.TeamColor opposingTeam;
        String opposingTeamName;
        if (username.equals(gameData.whiteUsername())) {
            currentTeam = ChessGame.TeamColor.WHITE;
            opposingTeam = ChessGame.TeamColor.BLACK;
            opposingTeamName = gameData.blackUsername();
        } else if (username.equals(gameData.blackUsername())) {
            currentTeam = ChessGame.TeamColor.BLACK;
            opposingTeam = ChessGame.TeamColor.WHITE;
            opposingTeamName = gameData.whiteUsername();
        } else {
            throw new InvalidCommandException("Error: you are not playing and thus cannot make a move.");
        }

        ChessGame game = gameData.game();
        ChessPosition startPosition = command.getMove().getStartPosition();
        ChessPosition endPosition = command.getMove().getEndPosition();
        ChessPiece piece = game.getBoard().getPiece(startPosition);

        // ensure it is our move
        if (currentTeam != game.getTeamTurn()) {
            throw new WrongTurnException("Error: It is not your turn!");
        }

        // verify move.
        game.makeMove(command.getMove());
        // Set next turn team.
        game.setTeamTurn(opposingTeam);
        // If all is well (and it should be if we reach this code), update database.
        GameData updatedGame = new GameData(
                gameData.gameID(),
                gameData.whiteUsername(),
                gameData.blackUsername(),
                gameData.gameName(),
                game
        );
        gameDAO.updateGame(updatedGame);

        // load game message for client.
        String loadMessage = new Gson().toJson(new ServerLoadGameMessage(updatedGame, currentTeam));
        // Send load game to all clients.
        wsConnections.notifyAll(gameID, loadMessage);

        // notify all others connected
        String message = username + " has moved " + piece + " " +
                getChessNotation(startPosition) + " to " +
                getChessNotation(endPosition) + ".";
        String notifyMessage = new Gson().toJson(new ServerNotificationMessage(message));
        wsConnections.notify(username, gameID, notifyMessage);

        // Determine if opposing team is in check or not.
        if (game.isInCheck(opposingTeam)) {
            message = opposingTeamName + " (" + opposingTeam + ") is in check.";
            // we must be in check to be in checkmate.
            if (game.isInCheckmate(opposingTeam)) {
                message = opposingTeamName + " (" + opposingTeam + ") is in checkmate.";
            }
            notifyMessage = new Gson().toJson(new ServerNotificationMessage(message));
            wsConnections.notifyAll(gameID, notifyMessage);
        } else if (game.isInStalemate(opposingTeam)) {
            message = opposingTeamName + " (" + opposingTeam + ") is in a stalemate.";
            notifyMessage = new Gson().toJson(new ServerNotificationMessage(message));
            wsConnections.notifyAll(gameID, notifyMessage);
        }

    }

    private void resignCommand(UserGameCommand command, Connection conn, String username) throws Exception {
        int gameID = command.getGameID();
        if (!wsConnections.verifyGame(conn, gameID)) {
            throw new InvalidCommandException("Error: User is attempting to " +
                    "resign from a game they are not connected to.");
        }

        GameData gameData = gameDAO.getGame(gameID);
        // to resign, we must verify that this person is a) a player and b) the game is in session.
        if (!username.equals(gameData.whiteUsername()) && !username.equals(gameData.blackUsername())) {
            throw new InvalidCommandException("Error: you are not playing the game.");
        }
        if (gameData.game().getGameOver()) {
            throw new InvalidCommandException("Error: the game is over.");
        }
        // set game as over.
        gameData.game().setGameOver(true);
        // update in server
        gameDAO.updateGame(gameData);
        // notify all clients.
        String message = username + " has resigned the game.";
        String notifyMessage = new Gson().toJson(new ServerNotificationMessage(message));
        wsConnections.notifyAll(gameID, notifyMessage);
    }

    private void leaveCommand(UserGameCommand command, Connection conn, String username) throws Exception {
        // update game to remove client from game.
        // if they are playing, remove them from the game. If they are observing, remove their connection.
        int gameID = command.getGameID();
        if (!wsConnections.verifyGame(conn, gameID)) {
            throw new InvalidCommandException("Error: User is attempting to " +
                    "leave a game they are not connected to.");
        }
        GameData gameData = gameDAO.getGame(gameID);

        GameData updatedGame;
        if (username.equals(gameData.whiteUsername())) {
            updatedGame = new GameData(
                    gameData.gameID(),
                    null,
                    gameData.blackUsername(),
                    gameData.gameName(),
                    gameData.game()
            );
            gameDAO.updateGame(updatedGame);
        } else if (username.equals(gameData.blackUsername())) {
            updatedGame = new GameData(
                    gameData.gameID(),
                    gameData.whiteUsername(),
                    null,
                    gameData.gameName(),
                    gameData.game()
            );
            gameDAO.updateGame(updatedGame);
        }
        // no matter who it is, remove their connection.
        wsConnections.removeConn(conn);
        // notify all clients. We can send it to all clients as the current client has been removed.
        String message = username + " has left the game.";
        String notifyMessage = new Gson().toJson(new ServerNotificationMessage(message));
        wsConnections.notifyAll(gameID, notifyMessage);
    }

    @Override
    public void handleClose(@NotNull WsCloseContext ctx) throws Exception {
        wsConnections.removeConn(new Connection(ctx.session));
        System.out.println("WebSocket Closed");
    }

    /**
     * Convert chess coordinates into chess notation.
     * <a href="https://en.wikipedia.org/wiki/Algebraic_notation_(chess)">...</a>
     */
    private String getChessNotation(ChessPosition position) {
        char[] letters = {'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h'};
        char col = letters[position.getColumn() - 1];
        // https://stackoverflow.com/questions/5071040/java-convert-integer-to-string
        String row = String.valueOf(position.getRow());
        return col + row;
    }
}
