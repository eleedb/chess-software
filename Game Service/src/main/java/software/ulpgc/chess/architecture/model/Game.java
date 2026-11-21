package software.ulpgc.chess.architecture.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.service.MoveValidator;

public class Game implements Iterable<Move>{
    private Board board;
    private Color currentTurn;
    private final List<Move> moveHistory;
    private MoveValidator rulesEngine;
    private State state;

    public Game( Board board, State state) {
        this(board, state, Color.WHITE);
    }
    public Game(Board board, State state, Color currentTurn) {
        this.board = board;
        this.currentTurn = currentTurn;
        this.moveHistory = new ArrayList<>();
        this.rulesEngine = new MoveValidator( currentTurn,board, state);
        this.state=state;
    }

    public void makeMove(Move move) throws InvalidMoveException {
        if (!rulesEngine.isValidMove(move)) {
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
        this.rulesEngine = new MoveValidator(currentTurn, board, state);
    }
    public Board getBoard() { return board; }
    public Color getCurrentTurn() { return currentTurn; }
    public List<Move> getMoveHistory() { return moveHistory; }

    public State getState() {
        return state;
    }

    @Override
    public Iterator<Move> iterator() {
        return moveHistory.iterator();
    }
}
