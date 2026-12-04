package websocket.messages;

import chess.ChessGame;
import model.GameData;

// See MasteryLS Phase 6
public class ServerLoadGameMessage extends ServerMessage {

    // add game meta data object here.
    private final GameData game;

    public ServerLoadGameMessage(GameData game) {
        super(ServerMessageType.LOAD_GAME);
        this.game = game;
    }

    public GameData getGame() {
        return game;
    }
}
