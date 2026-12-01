package websocket.messages;

import chess.ChessGame;

// See MasteryLS Phase 6
public class ServerLoadGameMessage extends ServerMessage {

    private final ChessGame game;

    public ServerLoadGameMessage(ChessGame game) {
        super(ServerMessageType.LOAD_GAME);
        this.game = game;
    }

    public ChessGame getGame() {
        return game;
    }
}
