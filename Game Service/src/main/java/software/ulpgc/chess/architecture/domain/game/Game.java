package software.ulpgc.chess.architecture.domain.game;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.rules.MoveValidator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static software.ulpgc.chess.architecture.domain.game.GameStatus.*;

/** Una partida de ajedrez: aplica las jugadas legales y calcula si ha terminado (mate, ahogado o tablas). */
public class Game {
    private static final MoveValidator VALIDATOR = new MoveValidator();

    private record Position(Board board, State state) {}

    private Board board;
    private State state;
    private int movesWithoutCaptureOrPawn;
    private GameStatus status;
    private final Map<Position, Integer> timesSeen = new HashMap<>();

    public Game() {
        this(Board.initial(), State.initial());
    }

    public Game(Board board, State state) {
        this.board = board;
        this.state = state;
        recordPosition();
    }

    public void makeMove(Move move) {
        if (status != ONGOING) throw new InvalidMoveException("La partida ha terminado.");
        if (!VALIDATOR.isLegal(move, board, state)) throw new InvalidMoveException("El movimiento no es válido.");

        Piece piece = board.pieceAt(move.from());
        Board next = board.move(move, state.enPassant());
        boolean capture = next.pieces().size() < board.pieces().size();
        movesWithoutCaptureOrPawn = piece.type() == PieceType.PAWN || capture ? 0 : movesWithoutCaptureOrPawn + 1;
        board = next;
        state = state.next(move, piece);
        recordPosition();
    }

    public List<Square> legalTargets(Square from) {
        return VALIDATOR.legalTargets(from, board, state);
    }

    public boolean isInCheck() {
        return board.isInCheck(state.turn());
    }

    public Board board() { return board; }
    public Color turn() { return state.turn(); }
    public GameStatus status() { return status; }

    private void recordPosition() {
        timesSeen.merge(new Position(board, state), 1, Integer::sum);
        status = computeStatus();
    }

    private GameStatus computeStatus() {
        if (!VALIDATOR.hasLegalMoves(board, state)) return isInCheck() ? CHECKMATE : STALEMATE;
        if (board.hasInsufficientMaterial()) return INSUFFICIENT_MATERIAL;
        if (movesWithoutCaptureOrPawn >= 100) return FIFTY_MOVE_RULE; // 50 jugadas de cada bando
        if (timesSeen.get(new Position(board, state)) >= 3) return THREEFOLD_REPETITION;
        return ONGOING;
    }
}
