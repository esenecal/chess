package websocket.commands;

import chess.ChessMove;

// See MasteryLS Phase 6
public class UserMakeMoveCommand extends UserGameCommand {

    private final ChessMove move;

    public UserMakeMoveCommand(String authToken, Integer gameID, ChessMove move) {
        super(CommandType.MAKE_MOVE, authToken, gameID);
        this.move = move;
    }

    public ChessMove getMove() {
        return move;
    }
}
