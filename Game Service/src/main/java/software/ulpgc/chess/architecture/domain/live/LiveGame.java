package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.exception.SeatTakenException;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;

import java.util.*;

/**
 * A game being played in real time. {@link MoveAction} and {@link GameReferee} apply the rules of chess; this class adds
 * what belongs to a live session: who is connected as each color, the clock, resignation and abandonment.
 * The game starts when both players are connected at the same time.
 */
public class LiveGame {
    private final String gameId;
    private final Players players;
    private Game game = new Game();
    private GameReferee referee = new GameReferee(game);
    private final Seats seats = new Seats();
    private final ChessClock clock;
    private final Map<Color, List<PieceType>> captured = new EnumMap<>(Color.class);

    private boolean started;
    private Move lastMove;
    private Capture lastCapture;
    private EndReason endReason;
    private Color endWinner;

    public LiveGame(String gameId, Players players, int secondsPerPlayer) {
        this.gameId = gameId;
        this.players = players;
        this.clock = new ChessClock(secondsPerPlayer);
        for (Color color : Color.values()) captured.put(color, new ArrayList<>());
    }

    /** Rebuilds a stored game by replaying its moves. */
    public static LiveGame resume(StoredGame stored, Players players, int secondsPerPlayer) {
        LiveGame live = new LiveGame(stored.id(), players, secondsPerPlayer);
        for (String uci : stored.moves()) live.apply(Move.fromUci(uci));
        live.lastCapture = null; // the capture animation only makes sense live
        live.endReason = stored.endReason();
        live.endWinner = stored.winner();
        return live;
    }

    /** A user connects: if they play in this game they take their color, otherwise they watch as a spectator. */
    public Optional<Color> join(String participantId, String userId) {
        Optional<Color> color = players.colorOf(userId);
        if (color.isEmpty()) {
            seats.watch(participantId);
            return color;
        }
        if (!seats.take(color.get(), participantId)) throw new SeatTakenException();
        if (seats.bothPlayersSeated()) started = true;
        return color;
    }

    /** The participant leaves. Returns true if that ends the game by abandonment. */
    public boolean leave(String participantId) {
        Optional<Color> color = seats.remove(participantId);
        if (color.isEmpty() || !started || isOver()) return false;
        end(EndReason.ABANDONED, color.get().opposite());
        return true;
    }

    /**
     * Throws InvalidMoveException if that color cannot make the move now: the game is not being played, it is not its
     * turn, or the rules of chess forbid it (how the piece moves, pieces in the way, own king in check...).
     * It changes nothing: MoveAction returns a new game, which is discarded here.
     */
    public void check(Color color, Move move) {
        if (!started) throw new InvalidMoveException("Waiting for the rival to connect.");
        if (isOver()) throw new InvalidMoveException("The game is over.");
        if (game.turn() != color) throw new InvalidMoveException("It is not your turn.");
        new MoveAction(game).execute(move);
    }

    public void play(Color color, Move move) {
        check(color, move);
        apply(move);
    }

    /** Returns true if the resignation ends the game. */
    public boolean resign(Color color) {
        if (!started || isOver()) return false;
        end(EndReason.RESIGNED, color.opposite());
        return true;
    }

    /** Subtracts one second from the side to move, only if both players are connected. Returns true if its time runs out. */
    public boolean tick() {
        if (!started || isOver() || !seats.bothPlayersSeated()) return false;
        Color turn = game.turn();
        if (!clock.tick(turn)) return false;
        end(EndReason.TIMEOUT, turn.opposite());
        return true;
    }

    public List<Square> legalTargets(Color color, Square from) {
        if (!started || isOver() || game.turn() != color) return List.of();
        return referee.legalTargets(from);
    }

    public boolean isOver() {
        return endReason != null || referee.status() != GameStatus.ONGOING;
    }

    /** RESIGNED, ABANDONED or TIMEOUT if the session ended it; otherwise, the status of the board (ONGOING, CHECKMATE...). */
    public String status() {
        return endReason != null ? endReason.name() : referee.status().name();
    }

    public Optional<Color> winner() {
        if (endReason != null) return Optional.ofNullable(endWinner);
        if (referee.status() == GameStatus.CHECKMATE) return Optional.of(game.turn().opposite());
        return Optional.empty();
    }

    public StoredGame snapshot() {
        return new StoredGame(gameId, history(), endReason, endWinner);
    }

    public String gameId() { return gameId; }
    public Players players() { return players; }
    public boolean isStarted() { return started; }
    public Board board() { return game.board(); }
    public Color turn() { return game.turn(); }
    public boolean isInCheck() { return referee.isInCheck(); }
    public int secondsLeft(Color color) { return clock.secondsLeft(color); }
    public List<PieceType> capturedBy(Color color) { return List.copyOf(captured.get(color)); }
    public Optional<Capture> lastCapture() { return Optional.ofNullable(lastCapture); }
    public Optional<Move> lastMove() { return Optional.ofNullable(lastMove); }
    public Optional<Color> colorOf(String participantId) { return seats.colorOf(participantId); }
    public List<String> participants() { return seats.participants(); }
    public boolean isEmpty() { return seats.isEmpty(); }

    /** The moves of the game, in order and in UCI notation. */
    public List<String> history() {
        List<String> history = new ArrayList<>();
        for (Move move : game) history.add(move.toUci());
        return List.copyOf(history);
    }

    private void apply(Move move) {
        Color mover = game.turn();
        Board before = game.board();
        game = new MoveAction(game).execute(move);
        referee = new GameReferee(game);
        lastCapture = capturedPiece(before, game.board(), mover.opposite()).orElse(null);
        if (lastCapture != null) captured.get(mover).add(lastCapture.piece().type());
        lastMove = move;
    }

    /** The enemy piece that was there before the move and no longer is (this also detects en passant captures). */
    private static Optional<Capture> capturedPiece(Board before, Board after, Color victim) {
        return before.pieces().entrySet().stream()
                .filter(entry -> entry.getValue().color() == victim && !entry.getValue().equals(after.pieceAt(entry.getKey())))
                .map(entry -> new Capture(entry.getKey(), entry.getValue()))
                .findFirst();
    }

    private void end(EndReason reason, Color winner) {
        endReason = reason;
        endWinner = winner;
    }
}
