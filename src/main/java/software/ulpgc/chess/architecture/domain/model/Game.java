package software.ulpgc.chess.architecture.domain.model;

import java.util.ArrayList;
import java.util.List;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.service.rules.ChessRulesEngine;

public class Game {
    private final String id;
    private Board board;
    private Color currentTurn;
    private final List<Move> moveHistory;
    private final ChessRulesEngine rulesEngine;
    private State state;

    public Game(String id, Board board, State state) {
        this.id = id;
        this.board = board;
        this.currentTurn = Color.WHITE;
        this.moveHistory = new ArrayList<>();
        this.rulesEngine = new ChessRulesEngine();
        this.state=state;
    }

    public void makeMove(Move move) throws InvalidMoveException {
        if (!rulesEngine.isValidMove(this.board, move, this.currentTurn, this.state)) {
            throw new InvalidMoveException("El movimiento no es válido.");
        }

        Piece movedPiece = board.pieceAt(move.squareFrom());
        Piece capturedPiece = board.pieceAt(move.squareTo());
        // Aplicar cambio físico al tablero
        this.board = board.move(move.squareFrom(), move.squareTo(), move.promotionPiece(), this.state.enPassantSquare());
        this.moveHistory.add(move);

        this.state = state.nextStateAfterMove(move, movedPiece, capturedPiece , this.currentTurn);

        // Cambiar turno
        this.currentTurn = (this.currentTurn == Color.WHITE) ? Color.BLACK : Color.WHITE;
    }
    public String getId() { return id; }
    public Board getBoard() { return board; }
    public Color getCurrentTurn() { return currentTurn; }
    public List<Move> getMoveHistory() { return moveHistory; }

    public State getState() {
        return state;
    }
}
