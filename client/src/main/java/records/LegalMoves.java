package records;

import chess.ChessPosition;

import java.util.Collection;

public record LegalMoves(ChessPosition startPosition, Collection<ChessPosition> validPositions) {
}
