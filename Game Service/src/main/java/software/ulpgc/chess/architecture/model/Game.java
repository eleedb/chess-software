package software.ulpgc.chess.architecture.model;

import java.util.*;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.service.MoveValidator;

public class Game implements Iterable<Move>{
    public record RepetitionKey(Board board, Color turn, boolean wk, boolean wq,
                                boolean bk, boolean bq, Square enPassant){}

    private Board board;
    private State state;
    private Color currentTurn;
    private GameStatus status = GameStatus.ONGOING;
    private final List<Move> moveHistory = new ArrayList<>();
    private final Map<RepetitionKey, Integer> repetitions = new HashMap<>();

    public Game( Board board, State state) {
        this(board, state, Color.WHITE);
    }
    public Game(Board board, State state, Color currentTurn) {
        this.board = board;
        this.state = state;
        this.currentTurn = currentTurn;
        register();
        this.status = computeStatus();
    }

    public void makeMove(Move move) throws InvalidMoveException {
        if (status != GameStatus.ONGOING) {
            throw new InvalidMoveException("La partida ha terminado: " + status);
        }

        MoveValidator validator = new MoveValidator(currentTurn, board, state);
        if (!validator.isValidMove(move)) {
            throw new InvalidMoveException("El movimiento no es válido.");
        }

        Piece movedPiece = board.pieceAt(move.squareFrom());
        Piece capturedPiece = board.pieceAt(move.squareTo());

        this.board = board.move(move.squareFrom(), move.squareTo(), move.promotionPiece(), state.enPassantSquare());
        this.state = state.nextStateAfterMove(move, movedPiece, capturedPiece , currentTurn);
        this.currentTurn = MoveValidator.opposite(currentTurn);
        this.moveHistory.add(move);

        register();
        status= computeStatus();
    }

    private void register() {
        repetitions.merge(key(), 1, Integer::sum);
    }

    private RepetitionKey key() {
        return new RepetitionKey(board, currentTurn, state.whiteCanCastleKingSide(),
                state.whiteCanCastleQueenSide(), state.blackCanCastleKingSide(),
                state.blackCanCastleQueenSide(), state.enPassantSquare());
    }

    private GameStatus computeStatus() {
        MoveValidator v = new MoveValidator(currentTurn, board, state);
        if (v.isCheckmate(currentTurn)) return GameStatus.CHECKMATE;
        if (v.isStalemate(currentTurn)) return GameStatus.STALEMATE;
        if (v.isInsufficientMaterial(board)) return GameStatus.INSUFFICIENT_MATERIAL;
        if (state.halfMoveClock() >= 100) return GameStatus.FIFTY_MOVE_RULE;
        if (repetitions.getOrDefault(key(), 0) >= 3) return GameStatus.THREEFOLD_REPETITION;
        return GameStatus.ONGOING;
    }

    public boolean isInCheck() {
        return new MoveValidator(currentTurn, board, state).isInCheck(currentTurn);
    }

    public Board getBoard() { return board; }
    public Color getCurrentTurn() { return currentTurn; }
    public State getState() { return state; }
    public GameStatus getStatus() { return status; }
    public List<Move> getMoveHistory() { return moveHistory; }

    @Override
    public Iterator<Move> iterator() {
        return moveHistory.iterator();
    }
}
