package ui;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;
import client.ClientState;
import model.GameData;
import model.GameMetaData;
import records.LegalMoves;

import java.util.Collection;

import static ui.EscapeSequences.ERASE_SCREEN;

/**
 * Functions for actually displaying various things. Set text to null and newline to true to just
 * display a newline.
 */
public class ClientView {

    private static final char[] COLUMN_LABEL = {'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h'};

    public static void displayText(String text, boolean newline) {
        if (!(text == null)) {
            System.out.print(text);
        }
        if (newline) {
            System.out.println();
        }
    }

    public static void displayError(String message) {
        System.err.println(message);
    }

    // display help messages.
    public static void displayHelp(ClientState state) {
        if (state == ClientState.LOGGED_OUT) {
            displayText(
                    // bless intelliJ for teaching me that this could be a text block.
                    """
                            Commands:
                            register - register account with username, password, and email.
                            login - login with username and password, and start playing chess!
                            help - display valid commands. Call this at any point.
                            quit - stop the application.
                            
                            Written in 2026 for BYU CS 240. Go Cougs!
                            """,
                    true
            );
        } else if (state == ClientState.IN_GAME) {
            displayText("""
                    Commands:
                    redraw - redraw the chess board.
                    legal - highlight the legal moves for a piece. A prompt will appear. Enter the piece position
                        in algebraic notation. Ex: e4
                    move - make a move. A prompt will appear. Enter your move in algebraic notation, <start position>
                        <end position>. If a promotion is possible, add the type the piece is promoting to.
                        Ex: e4 e8 queen
                    help - display valid commands.
                    leave - leave the game.
                    resign - resign and end the game, thus locking it.
                    """, true);
        } else {
            displayText("""
                            Commands:
                            create - create a game with name.
                            list - list all games that are in the server.
                            join - join a game as white or black.
                            observe - watch a game without playing.
                            help - display valid commands. Call this at any point.
                            logout - log out and return to home screen.
                            """,
                    true);
        }
    }

    public static String formatGameMetaData(GameMetaData game) {
        String whiteUsername;
        String blackUsername;
        if (game.whiteUsername() == null) {
            whiteUsername = "NO PLAYER";
        } else {
            whiteUsername = game.whiteUsername();
        }

        if (game.blackUsername() == null) {
            blackUsername = "NO PLAYER";
        } else {
            blackUsername = game.blackUsername();
        }
        return "[" + game.gameID() + "] - " + game.gameName() +
                " | " + whiteUsername + " | " + blackUsername;
    }

    public static void loadGame(ChessGame game, ChessGame.TeamColor teamColor) {
        System.out.println();
        // print board
        if (teamColor == ChessGame.TeamColor.WHITE || teamColor == null) {
            renderWhiteBoard(game, null);
        } else if (teamColor == ChessGame.TeamColor.BLACK) {
            renderBlackBoard(game, null);
        }
        System.out.println();
    }

    public static void legalMoves(ChessGame game, ChessGame.TeamColor teamColor,
                                  LegalMoves legalMoves) {
        // same code as the legal moves, just now we pass in the legal positions.
        if (teamColor == ChessGame.TeamColor.WHITE || teamColor == null) {
            renderWhiteBoard(game, legalMoves);
        } else if (teamColor == ChessGame.TeamColor.BLACK) {
            renderBlackBoard(game, legalMoves);
        }
        System.out.println();
    }

    /**
     * Code for rendering a board from the POV of the white team.
     *
     * @param game       the chess game.
     * @param validMoves null if we just want to render the board normally.
     */
    private static void renderWhiteBoard(ChessGame game, LegalMoves legalMoves) {
        // iterate through the board.
        ChessBoard board = game.getBoard();
        displayText(EscapeSequences.RESET_TEXT_COLOR, false);
        displayText(EscapeSequences.RESET_BG_COLOR, false);

        // start at top.
        displayText(EscapeSequences.SET_BG_COLOR_BLACK + "   ", false);
        for (int x = 0; x < 8; x++) {
            displayText(EscapeSequences.SET_BG_COLOR_BLACK + " " +
                    COLUMN_LABEL[x] + EscapeSequences.ALMOST_EMPTY, false);
        }
        displayText(EscapeSequences.SET_BG_COLOR_BLACK + "   ", false);
        displayText(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR, true);

        // the actual rendering of the board.
        for (int y = 8; y > 0; y--) {
            displayText(EscapeSequences.SET_BG_COLOR_BLACK + " " + y + " ", false);
            for (int x = 1; x < 9; x++) {
                // if this is a valid move call and this position is in the validMoves collection, print it a
                // fun color.
                if (legalMoves != null && legalMoves.validPositions().contains(new ChessPosition(y, x))) {
                    printSquare(board, y, x, true);
                } else if (legalMoves != null && legalMoves.startPosition().equals(new ChessPosition(y, x))) {
                    printStartSquare(board, y, x);
                } else {
                    // otherwise, we just print normally.
                    printSquare(board, y, x, false);
                }
            }
            //
            displayText(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR, false);
            displayText(EscapeSequences.SET_BG_COLOR_BLACK + " " + y + " ", false);
            displayText(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR, true);
        }
        displayText(EscapeSequences.SET_BG_COLOR_BLACK + "   ", false);
        for (int x = 0; x < 8; x++) {
            displayText(EscapeSequences.SET_BG_COLOR_BLACK + " " +
                    COLUMN_LABEL[x] + EscapeSequences.ALMOST_EMPTY, false);
        }
        displayText(EscapeSequences.SET_BG_COLOR_BLACK + "   ", false);
        displayText(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR, false);
    }

    private static void renderBlackBoard(ChessGame game, LegalMoves legalMoves) {
        // iterate through the board.
        ChessBoard board = game.getBoard();
        displayText(EscapeSequences.RESET_TEXT_COLOR, false);
        displayText(EscapeSequences.RESET_BG_COLOR, false);

        // start at top.
        displayText(EscapeSequences.SET_BG_COLOR_BLACK + "   ", false);
        for (int x = 7; x > -1; x--) {
            displayText(EscapeSequences.SET_BG_COLOR_BLACK + " " +
                    COLUMN_LABEL[x] + EscapeSequences.ALMOST_EMPTY, false);
        }
        displayText(EscapeSequences.SET_BG_COLOR_BLACK + "   ", false);
        displayText(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR, true);
        for (int y = 1; y < 9; y++) {
            displayText(EscapeSequences.SET_BG_COLOR_BLACK + " " + y + " ", false);
            for (int x = 8; x > 0; x--) {
                if (legalMoves != null && legalMoves.validPositions().contains(new ChessPosition(y, x))) {
                    printSquare(board, y, x, true);
                } else if (legalMoves != null && legalMoves.startPosition().equals(new ChessPosition(y, x))) {
                    printStartSquare(board, y, x);
                } else {
                    // otherwise, we just print normally.
                    printSquare(board, y, x, false);
                }
            }
            displayText(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR, false);
            displayText(EscapeSequences.SET_BG_COLOR_BLACK + " " + y + " ", false);
            displayText(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR, true);
        }
        displayText(EscapeSequences.SET_BG_COLOR_BLACK + "   ", false);
        for (int x = 7; x > -1; x--) {
            displayText(EscapeSequences.SET_BG_COLOR_BLACK + " " +
                    COLUMN_LABEL[x] + EscapeSequences.ALMOST_EMPTY, false);
        }
        displayText(EscapeSequences.SET_BG_COLOR_BLACK + "   ", false);
        displayText(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR, false);
    }

    private static void printSquare(ChessBoard board, int y, int x, boolean validMove) {
        ChessPiece piece = board.getPiece(new ChessPosition(y, x));
        String pieceIcon = getPieceIcon(piece);

        // context thing.
        boolean isBlack = (y % 2 == 1 && x % 2 == 1) || (y % 2 == 0 && x % 2 == 0);

        if (validMove) {
            // if it is a validMove, then we render it in shades of green.
            pieceIcon = EscapeSequences.SET_BG_COLOR_BLUE + pieceIcon;

            if (isBlack) {
                // determine if it is a black square to be rendered
                pieceIcon = EscapeSequences.SET_BG_COLOR_DARK_GREEN + pieceIcon;
            } else {
                // otherwise, it is a valid move to a white square.
                pieceIcon = EscapeSequences.SET_BG_COLOR_GREEN + pieceIcon;
            }

        } else {
            // not a validMove.
            if (isBlack) {
                // determine if it is a black square to be rendered
                pieceIcon = EscapeSequences.SET_BG_COLOR_DARK_GREY + pieceIcon;
            } else {
                // otherwise, it is a valid move to a white square.
                pieceIcon = EscapeSequences.SET_BG_COLOR_LIGHT_GREY + pieceIcon;
            }
        }
        displayText(pieceIcon, false);
        // clear color.
    }

    /**
     * render the starting piece in blue.
     */
    private static void printStartSquare(ChessBoard board, int y, int x) {
        ChessPiece piece = board.getPiece(new ChessPosition(y, x));
        String pieceIcon = getPieceIcon(piece);
        pieceIcon = EscapeSequences.SET_BG_COLOR_BLUE + pieceIcon;
        displayText(pieceIcon, false);
    }

    private static String getPieceIcon(ChessPiece piece) {
        String pieceIcon;
        String pieceColor;
        if (piece == null) {
            // no piece. set to empty.
            pieceIcon = EscapeSequences.EMPTY;
            return pieceIcon;
        } else if (piece.getTeamColor() == ChessGame.TeamColor.WHITE) {
            pieceColor = EscapeSequences.SET_TEXT_COLOR_YELLOW;
            switch (piece.getPieceType()) {
                case KING:
                    pieceIcon = EscapeSequences.WHITE_KING;
                    break;
                case QUEEN:
                    pieceIcon = EscapeSequences.WHITE_QUEEN;
                    break;
                case BISHOP:
                    pieceIcon = EscapeSequences.WHITE_BISHOP;
                    break;
                case KNIGHT:
                    pieceIcon = EscapeSequences.WHITE_KNIGHT;
                    break;
                case ROOK:
                    pieceIcon = EscapeSequences.WHITE_ROOK;
                    break;
                case PAWN:
                    pieceIcon = EscapeSequences.WHITE_PAWN;
                    break;
                default:
                    pieceIcon = EscapeSequences.EMPTY;
                    break;
            }
        } else {
            pieceColor = EscapeSequences.SET_TEXT_COLOR_RED;
            switch (piece.getPieceType()) {
                case KING:
                    pieceIcon = EscapeSequences.BLACK_KING;
                    break;
                case QUEEN:
                    pieceIcon = EscapeSequences.BLACK_QUEEN;
                    break;
                case BISHOP:
                    pieceIcon = EscapeSequences.BLACK_BISHOP;
                    break;
                case KNIGHT:
                    pieceIcon = EscapeSequences.BLACK_KNIGHT;
                    break;
                case ROOK:
                    pieceIcon = EscapeSequences.BLACK_ROOK;
                    break;
                case PAWN:
                    pieceIcon = EscapeSequences.WHITE_PAWN;
                    break;
                default:
                    pieceIcon = EscapeSequences.EMPTY;
                    break;
            }
        }

        return pieceColor + pieceIcon;
    }
}
