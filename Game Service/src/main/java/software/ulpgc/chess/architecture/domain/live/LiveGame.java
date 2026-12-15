package software.ulpgc.chess.architecture.domain.live;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.exception.SeatTakenException;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;

import java.util.*;

/**
 * Partida que se está jugando en tiempo real. Las reglas del ajedrez las aplican {@link MoveAction} y {@link GameReferee}; esta clase añade
 * lo propio de una sesión en vivo: quién está conectado en cada color, el reloj, la rendición y el abandono.
 * La partida empieza cuando los dos jugadores están conectados a la vez.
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

    /** Reconstruye una partida guardada volviendo a jugar sus jugadas. */
    public static LiveGame resume(StoredGame stored, Players players, int secondsPerPlayer) {
        LiveGame live = new LiveGame(stored.id(), players, secondsPerPlayer);
        for (String uci : stored.moves()) live.apply(Move.fromUci(uci));
        live.lastCapture = null; // la animación de la captura solo tiene sentido en directo
        live.endReason = stored.endReason();
        live.endWinner = stored.winner();
        return live;
    }

    /** Un usuario se conecta: si juega en esta partida ocupa su color y si no, la mira como espectador. */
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

    /** El participante se va. Devuelve true si eso termina la partida por abandono. */
    public boolean leave(String participantId) {
        Optional<Color> color = seats.remove(participantId);
        if (color.isEmpty() || !started || isOver()) return false;
        end(EndReason.ABANDONED, color.get().opposite());
        return true;
    }

    public void play(Color color, Move move) {
        if (!started) throw new InvalidMoveException("Esperando a que se conecte el rival.");
        if (isOver()) throw new InvalidMoveException("La partida ha terminado.");
        if (game.turn() != color) throw new InvalidMoveException("No es tu turno.");
        apply(move);
    }

    /** Devuelve true si la rendición termina la partida. */
    public boolean resign(Color color) {
        if (!started || isOver()) return false;
        end(EndReason.RESIGNED, color.opposite());
        return true;
    }

    /** Resta un segundo al bando que mueve, solo si los dos jugadores están conectados. Devuelve true si se acaba el tiempo. */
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

    /** RESIGNED, ABANDONED o TIMEOUT si terminó por la sesión; si no, el estado del tablero (ONGOING, CHECKMATE...). */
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

    /** Las jugadas de la partida, en orden y en notación UCI. */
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

    /** La pieza rival que había antes de la jugada y ya no está (así también se detecta la captura al paso). */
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
