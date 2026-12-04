package websocket.messages;

import chess.ChessGame;
import model.GameData;

// See MasteryLS Phase 6
public class ServerLoadGameMessage extends ServerMessage {

    // add game meta data object here.
    private final GameData game;
    private final ChessGame.TeamColor team;

    /**
     * game is the gameData
     * team is the team color of the player who is connecting, retrieving comms, etc. If they are an observer,
     * it is null.
     */
    public ServerLoadGameMessage(GameData game, ChessGame.TeamColor team) {
        super(ServerMessageType.LOAD_GAME);
        this.game = game;
        this.team = team;
    }

    public GameData getGame() {
        return game;
    }

    public ChessGame.TeamColor getTeam() {
        return team;
    }
}
