package client;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPiece.PieceType;
import chess.ChessPosition;
import exceptions.BadRequestException;
import exceptions.InvalidAuthException;
import exceptions.NonExistentGameException;
import model.AuthData;
import model.GameData;
import model.GameMetaData;
import records.LoginData;
import records.RegisterData;
import records.LegalMoves;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;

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
        currentTeam = teamColor;
        facade.playGame(teamColor, gameID, authData.authToken());
    }

    public Collection<GameMetaData> listGames() throws Exception {
        checkAuthNotNull();
        return facade.listGames(authData.authToken());
    }

    public void makeMove(String[] moves) throws Exception {
        // https://www.geeksforgeeks.org/java/convert-a-string-to-character-array-in-java/
        checkAuthNotNull();
        checkCurrentGameNotNull();

        // extract and check positions.
        if (moves[0].length() != 2 || moves[1].length() != 2) {
            // Check that we have the proper length for our algebraic notation.
            throw new IllegalArgumentException("Error: algebraic notation required.");
        }
        int startPositionX = rowCharToInt(moves[0].toCharArray()[0]);
        int startPositionY = colCharToInt(moves[0].toCharArray()[1]);
        ChessPosition startPosition = new ChessPosition(startPositionY, startPositionX);

        int endPositionX = rowCharToInt(moves[1].toCharArray()[0]);
        int endPositionY = colCharToInt(moves[1].toCharArray()[1]);
        ChessPosition endPosition = new ChessPosition(endPositionY, endPositionX);

        PieceType promotionPiece;
        if (moves.length == 3) {
            // we have a promotion!
            promotionPiece = convertStringPromotionPiece(moves[2]);
        } else {
            // no promotion
            promotionPiece = null;
        }

        // construct a chess move.
        ChessMove move = new ChessMove(startPosition, endPosition, promotionPiece);

        // send it to the server facade.
        facade.makeMove(currentGame.gameID(), authData.authToken(), move);
    }

    public void resignGame() throws Exception {
        checkCurrentGameNotNull();
        facade.resignGame(currentGame.gameID(), authData.authToken());
    }

    // leave -- set currentGame to null;

    public void observeGame(int gameID) throws Exception {
        checkAuthNotNull();
        facade.observeGame(gameID, authData.authToken());
    }

    public LegalMoves legalMoves(String position) throws Exception {
        checkAuthNotNull();
        checkCurrentGameNotNull();

        // get the piece.
        // if we do not have 2 characters in our array, throw exception.
        if (position.length() != 2) {
            throw new IllegalArgumentException("Error: algebraic notation required.");
        }
        int x = rowCharToInt(position.toCharArray()[0]);
        int y = colCharToInt(position.toCharArray()[1]);
        ChessPosition pos = new ChessPosition(y, x);

        // get legal moves for that position
        ChessGame game = currentGame.game();
        Collection<ChessMove> moves = game.validMoves(pos);
        // just ensure that the legal moves is not null.
        if (moves == null) {
            throw new BadRequestException("Error: there is no piece at this position!");
        }

        // iterate over all the moves and get the end move. That gives us the squares that must be highlighted.
        ArrayList<ChessPosition> validPositions = new ArrayList<>();
        for (ChessMove move : moves) {
            validPositions.add(move.getEndPosition());
        }

        // return LegalMoves object.
        return new LegalMoves(pos, validPositions);
    }

    // called on a websocket load_game. Gives an updated copy of the game. We do not get team data, because
    // that is already saved on creation.
    public void retrieveGameData(GameData data) {
        currentGame = data;
    }

    public void leaveGame() throws Exception {
        checkCurrentGameNotNull();
        checkAuthNotNull();
        facade.leaveGame(currentGame.gameID(), authData.authToken());
        // set game data to null
        currentGame = null;
        currentTeam = null;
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

    private int rowCharToInt(char row) throws IllegalArgumentException {
        // https://stackoverflow.com/questions/9213883/in-java-what-is-idiomatically-most-similar-to- ...
        // raising-a-python-valueerror
        // IntelliJ very kindly switched this to an enhanced switch statement.
        return switch (row) {
            case 'a' -> 1;
            case 'b' -> 2;
            case 'c' -> 3;
            case 'd' -> 4;
            case 'e' -> 5;
            case 'f' -> 6;
            case 'g' -> 7;
            case 'h' -> 8;
            default -> throw new IllegalArgumentException("Error: algebraic notation required.");
        };
    }

    private int colCharToInt(char col) throws IllegalArgumentException {
        // https://stackoverflow.com/questions/3661413/how-to-cast-an-object-to-an-int
        return switch (col) {
            case '1' -> 1;
            case '2' -> 2;
            case '3' -> 3;
            case '4' -> 4;
            case '5' -> 5;
            case '6' -> 6;
            case '7' -> 7;
            case '8' -> 8;
            default -> throw new IllegalArgumentException("Error: algebraic notation required.");
        };
    }

    private PieceType convertStringPromotionPiece(String piece) throws IllegalArgumentException {
        switch (piece) {
            case "rook" -> {
                return PieceType.ROOK;
            }
            case "knight" -> {
                return PieceType.KNIGHT;
            }
            case "bishop" -> {
                return PieceType.BISHOP;
            }
            case "queen" -> {
                return PieceType.QUEEN;
            }
            default -> {
                throw new IllegalArgumentException("Error: Enter a valid promotion (rook, knight, bishop, queen).");
            }
        }
    }
}
