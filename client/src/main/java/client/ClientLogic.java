package client;

import chess.ChessGame;
import client.exceptions.InvalidAuthException;
import client.exceptions.NonExistentGameException;
import model.AuthData;
import model.GameData;
import model.GameMetaData;
import records.LoginData;
import records.RegisterData;

import java.util.Collection;

public class ClientLogic {

    // server connection information
    private final String host;
    private final int port;
    // the current game the client is in.
    private GameData currentGame;
    // null if they are just viewing.
    private ChessGame.TeamColor currentTeam;

    // The auth data, or whether someone is logged in.
    // kept here, because the specific authToken is not a concern to the repl.
    private AuthData authData;
    private final ServerFacade facade;

    public ClientLogic() throws Exception {
        this.host = "localhost";
        this.port = 8080;
        // initialize with null so that we can't use it until defined.
        this.authData = null;
        this.facade = new ServerFacade(host, port, this);
        this.currentGame = null;
        this.currentTeam = null;
    }

    /**
     * Register user.
     *
     * @param username Username String
     * @param password Password String
     * @param email    Email String
     * @return String containing message
     */
    public void register(String username, String password, String email) throws Exception {
        RegisterData data = new RegisterData(username, password, email);
        authData = facade.registerUser(data);
    }

    /**
     * Log in the user
     *
     * @param username username string
     * @param password password string
     */
    public void login(String username, String password) throws Exception {
        LoginData loginData = new LoginData(username, password);
        authData = facade.loginUser(loginData);
    }

    public void logout() throws Exception {
        checkAuthNotNull();
        facade.logoutUser(authData.authToken());
        // clear authData
        authData = null;
    }

    public int createGame(String gameName) throws Exception {
        checkAuthNotNull();
        return facade.createGame(gameName, authData.authToken());
    }

    public void joinGame(int gameID, String team) throws Exception {
        checkAuthNotNull();
        // convert to team color. team is
        // Guaranteed to be white or black due to checking the input at the repl.
        ChessGame.TeamColor teamColor;
        if (team.equals("WHITE")) {
            teamColor = ChessGame.TeamColor.WHITE;
        } else {
            teamColor = ChessGame.TeamColor.BLACK;
        }
        facade.playGame(teamColor, gameID, authData.authToken());
    }

    public Collection<GameMetaData> listGames() throws Exception {
        checkAuthNotNull();
        return facade.listGames(authData.authToken());
    }

    public void resignGame() throws Exception {
        checkCurrentGameNotNull();
        facade.resignGame(currentGame.gameID(), authData.authToken());
        currentGame = null;
        currentTeam = null;
    }

    // leave -- set currentGame to null;

    public void observeGame(int gameID) throws Exception {
        checkAuthNotNull();
        facade.observeGame(gameID, authData.authToken());
    }

    // called on a websocket load_game. Gives an updated copy of the game.
    public void retrieveGameData(GameData data, ChessGame.TeamColor team) {
        currentGame = data;
        currentTeam = team;
    }

    public void leaveGame() throws Exception {
        checkCurrentGameNotNull();
        checkAuthNotNull();
        facade.leaveGame(currentGame.gameID(), authData.authToken());
        // set game data to null
        currentGame = null;
        currentTeam = null;
    }

    public void displayLegalMoves() throws Exception {
        checkCurrentGameNotNull();
        // code for displaying legal moves.
    }

    public GameData getCurrentGame() {
        return currentGame;
    }

    public AuthData getAuthData() {
        return authData;
    }

    public ChessGame.TeamColor getCurrentTeam() {
        return currentTeam;
    }

    // for checking.
    private void checkAuthNotNull() throws Exception {
        if (authData == null) {
            throw new InvalidAuthException("You are not logged in or otherwise have an invalid authentication");
        }
    }

    private void checkCurrentGameNotNull() throws Exception {
        if (currentGame == null) {
            throw new NonExistentGameException("Error: this game does not exist.");
        }
    }
}
