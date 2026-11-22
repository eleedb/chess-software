package software.ulpgc.chess.architecture.model.live;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.exception.SeatTakenException;
import software.ulpgc.chess.architecture.domain.service.CaptureDetector;
import software.ulpgc.chess.architecture.domain.service.LegalMovesFinder;
import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.model.*;

import java.util.*;

/**
 * Una partida guardada que se está jugando en tiempo real.
 * Contiene las reglas de la sesión (quién se sienta en cada color, turnos, reloj, rendición, abandono)
 * y delega las reglas del ajedrez en {@link Game}. Se reconstruye a partir de un {@link StoredGame}
 * y produce el {@link StoredGame} que hay que guardar ({@link #snapshot()}).
 * No es thread-safe: quien la use debe sincronizar sobre ella.
 */
public class LiveGame {
    public static final int DEFAULT_SECONDS_PER_PLAYER = 300;

    private final String gameId;
    private final Players players;
    private final Game game = new Game(Board.initial(), State.initial());
    private final Seats seats = new Seats();
    private final ChessClock clock;
    private final CaptureDetector captureDetector = new CaptureDetector();
    private final LegalMovesFinder legalMoves = new LegalMovesFinder();
    private final List<String> history = new ArrayList<>();
    private final Map<Color, List<PieceType>> capturedBy = new EnumMap<>(Color.class);

    private boolean started;
    private Capture lastCapture;
    private Move lastMove;
    private EndReason endReason;
    private Color endWinner;

    public LiveGame(String gameId, Players players, int secondsPerPlayer) {
        this.gameId = gameId;
        this.players = players;
        this.clock = new ChessClock(secondsPerPlayer);
        for (Color color : Color.values()) capturedBy.put(color, new ArrayList<>());
    }

    /** Reconstruye la partida a partir de lo guardado (jugadas y, si lo hubo, final por rendición/abandono/tiempo). */
    public static LiveGame resume(StoredGame stored, Players players, int secondsPerPlayer) {
        LiveGame live = new LiveGame(stored.id(), players, secondsPerPlayer);
        for (String uci : stored.moves()) live.apply(Move.fromUci(uci, live.game.getCurrentTurn()));
        live.lastCapture = null; // la animación de captura solo tiene sentido para jugadas en directo
        if (stored.endedOffBoard()) live.end(stored.endReason(), stored.winner());
        // started sigue en false: tras reanudar, el reloj y el abandono solo cuentan cuando vuelvan a estar los dos
        return live;
    }

    // ------------------------------------------------------------ Asientos

    /**
     * Un usuario se conecta. Si juega en esta partida ocupa su color; si no, la mira como espectador.
     * La partida empieza cuando los dos jugadores están conectados a la vez.
     *
     * @return el color con el que juega, o vacío si es espectador
     * @throws SeatTakenException si ese jugador ya está conectado desde otra conexión
     */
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
        end(EndReason.ABANDONED, MoveValidator.opposite(color.get()));
        return true;
    }

    public Optional<Color> colorOf(String participantId) {
        return seats.colorOf(participantId);
    }

    public Collection<String> participants() {
        return seats.participants();
    }

    public boolean isEmpty() {
        return seats.isEmpty();
    }

    // ------------------------------------------------------------ Acciones

    public void play(Color color, Square from, Square to, PieceType promotion) {
        if (!started) throw new InvalidMoveException("Esperando a que se conecte el rival.");
        if (isOver()) throw new InvalidMoveException("La partida ha terminado.");
        if (game.getCurrentTurn() != color) throw new InvalidMoveException("No es tu turno.");
        apply(new Move(from, to, color, promotion));
    }

    private void apply(Move move) {
        Optional<Capture> capture = captureDetector.detect(game.getBoard(), move); // antes de mover
        game.makeMove(move); // si es ilegal lanza excepción y no se registra nada

        lastCapture = capture.orElse(null);
        capture.ifPresent(c -> capturedBy.get(move.playerColor()).add(c.piece()));
        history.add(uci(move));
        lastMove = move;
    }

    /** Devuelve true si la rendición ha terminado la partida. */
    public boolean resign(Color color) {
        if (!started || isOver()) return false;
        end(EndReason.RESIGNED, MoveValidator.opposite(color));
        return true;
    }

    /** Avanza el reloj un segundo. Solo corre mientras los dos jugadores están conectados. */
    public boolean tick() {
        if (!started || isOver() || !seats.bothPlayersSeated()) return false;
        Color turn = game.getCurrentTurn();
        if (!clock.tick(turn)) return false;
        end(EndReason.TIMEOUT, MoveValidator.opposite(turn));
        return true;
    }

    /** Destinos legales desde una casilla; vacío si no es el turno de ese color. */
    public List<Square> legalTargets(Color color, Square from) {
        if (!started || isOver() || game.getCurrentTurn() != color) return List.of();
        return legalMoves.targetsFrom(game, from);
    }

    private void end(EndReason reason, Color winner) {
        this.endReason = reason;
        this.endWinner = winner;
    }

    /** Lo que hay que persistir de esta partida. */
    public StoredGame snapshot() {
        return new StoredGame(gameId, history, endReason, endWinner);
    }

    private static String uci(Move move) {
        String base = move.squareFrom().notation() + move.squareTo().notation();
        if (move.promotionPiece() == null) return base;
        return base + switch (move.promotionPiece()) {
            case QUEEN -> "q";
            case ROOK -> "r";
            case BISHOP -> "b";
            case KNIGHT -> "n";
            default -> throw new IllegalArgumentException("Promoción inválida: " + move.promotionPiece());
        };
    }

    // -------------------------------------------------------------- Estado

    public boolean isOver() {
        return endReason != null || game.getStatus() != GameStatus.ONGOING;
    }

    /** RESIGNED/ABANDONED/TIMEOUT si terminó por la sesión; si no, el estado del tablero. */
    public String status() {
        return endReason != null ? endReason.name() : game.getStatus().name();
    }

    public Optional<Color> winner() {
        if (endReason != null) return Optional.ofNullable(endWinner);
        if (game.getStatus() == GameStatus.CHECKMATE) return Optional.of(MoveValidator.opposite(game.getCurrentTurn()));
        return Optional.empty();
    }

    public String gameId() { return gameId; }
    public Players players() { return players; }
    public boolean isStarted() { return started; }
    public Board board() { return game.getBoard(); }
    public Color turn() { return game.getCurrentTurn(); }
    public boolean isInCheck() { return game.isInCheck(); }
    public int secondsLeft(Color color) { return clock.secondsLeft(color); }
    public List<String> history() { return List.copyOf(history); }
    public List<PieceType> capturedBy(Color color) { return List.copyOf(capturedBy.get(color)); }
    public Optional<Capture> lastCapture() { return Optional.ofNullable(lastCapture); }
    public Optional<Move> lastMove() { return Optional.ofNullable(lastMove); }
}
