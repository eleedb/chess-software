package software.ulpgc.frontend.infrastructure.mock;

import software.ulpgc.frontend.architecture.model.GameState;
import software.ulpgc.frontend.architecture.model.Match;
import software.ulpgc.frontend.architecture.model.PieceType;
import software.ulpgc.frontend.architecture.model.Position;
import software.ulpgc.frontend.architecture.model.Side;
import software.ulpgc.frontend.architecture.ports.GameConnection;
import software.ulpgc.frontend.architecture.ports.GameListener;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Partida de mentira. NO aplica las reglas (son cosa de GameService): deja mover a cualquier casilla sin pieza
 * propia, y gana quien captura el rey. El rival contesta avanzando un peón y, si no puede, se rinde.
 */
class MockGame implements GameConnection {
    private static final String FILES = "abcdefgh";

    private final Match match;
    private final Side mySide;
    private final long rivalDelay;
    private final GameListener listener;
    private final List<String> history = new ArrayList<>();
    private final List<PieceType> capturedByWhite = new ArrayList<>();
    private final List<PieceType> capturedByBlack = new ArrayList<>();
    private final char[][] board = { // board[0] es la fila 8; el punto es una casilla vacía
            "rnbqkbnr".toCharArray(), "pppppppp".toCharArray(), "........".toCharArray(), "........".toCharArray(),
            "........".toCharArray(), "........".toCharArray(), "PPPPPPPP".toCharArray(), "RNBQKBNR".toCharArray()};
    private Side turn = Side.WHITE;
    private Side winner;
    private String status = "ONGOING";
    private GameState.LastMove lastMove;
    private GameState.Capture lastCapture;

    MockGame(Match match, Side mySide, long rivalDelay, GameListener listener) {
        this.match = match;
        this.mySide = mySide;
        this.rivalDelay = rivalDelay;
        this.listener = listener;
    }

    void start() {
        listener.onJoined(mySide);
        publish();
        if (mySide == Side.BLACK) letRivalMove();
    }

    @Override
    public void askLegalMoves(String from) {
        List<String> targets = new ArrayList<>();
        for (char file : FILES.toCharArray())
            for (int rank = 1; rank <= 8; rank++)
                if (!isMine("" + file + rank)) targets.add("" + file + rank);
        listener.onLegalMoves(from, targets);
    }

    @Override
    public void move(String from, String to, String promotion) {
        synchronized (listener) {
            apply(from, to, promotion);
            publish();
        }
        letRivalMove();
    }

    @Override
    public void resign() {
        synchronized (listener) {
            end("RESIGNED", mySide.opposite());
            publish();
        }
    }

    @Override
    public void close() {
    }

    private void letRivalMove() {
        if (rivalDelay == 0) rivalMove();
        else CompletableFuture.delayedExecutor(rivalDelay, TimeUnit.MILLISECONDS).execute(this::rivalMove);
    }

    /** Usa el mismo candado que LiveGame (el listener), porque puede llegar por otro hilo. */
    private void rivalMove() {
        synchronized (listener) {
            if (winner != null) return;
            advanceAnyPawn();
            publish();
        }
    }

    private void advanceAnyPawn() {
        char pawn = mySide == Side.WHITE ? 'p' : 'P';
        int step = mySide == Side.WHITE ? -1 : 1;
        for (char file : FILES.toCharArray())
            for (int rank = 2; rank <= 7; rank++) {
                String from = "" + file + rank, to = "" + file + (rank + step);
                if (get(from) != pawn || get(to) != '.') continue;
                apply(from, to, to.endsWith("1") || to.endsWith("8") ? "Q" : null);
                return;
            }
        end("RESIGNED", mySide);
    }

    private void end(String status, Side winner) {
        this.status = status;
        this.winner = winner;
    }

    private void apply(String from, String to, String promotion) {
        char piece = promotion == null ? get(from) : promotion.charAt(0);
        capture(to);
        set(to, turn == Side.WHITE ? Character.toUpperCase(piece) : Character.toLowerCase(piece));
        set(from, '.');
        history.add(from + to + (promotion == null ? "" : promotion.toLowerCase()));
        lastMove = new GameState.LastMove(from, to);
        turn = turn.opposite();
    }

    private void capture(String square) {
        lastCapture = null;
        if (get(square) == '.') return;
        lastCapture = new GameState.Capture(square, PieceType.of(get(square)), turn.opposite());
        (turn == Side.WHITE ? capturedByWhite : capturedByBlack).add(lastCapture.piece());
        if (lastCapture.piece() == PieceType.KING) end("CHECKMATE", turn);
    }

    private void publish() {
        listener.onState(new GameState(match.whitePlayerId(), match.blackPlayerId(), fen(), turn, true, winner != null,
                status, winner, false, 300, 300, List.copyOf(history),
                List.copyOf(capturedByWhite), List.copyOf(capturedByBlack), lastMove, lastCapture));
    }

    /** Cada casilla vacía se escribe como "1", así no hay que contar las seguidas. */
    private String fen() {
        List<String> rows = new ArrayList<>();
        for (char[] row : board) rows.add(new String(row).replace('.', '1'));
        return String.join("/", rows);
    }

    private boolean isMine(String square) {
        return get(square) != '.' && Position.sideOf(get(square)) == mySide;
    }

    private char get(String square) {
        return board['8' - square.charAt(1)][FILES.indexOf(square.charAt(0))];
    }

    private void set(String square, char piece) {
        board['8' - square.charAt(1)][FILES.indexOf(square.charAt(0))] = piece;
    }
}
