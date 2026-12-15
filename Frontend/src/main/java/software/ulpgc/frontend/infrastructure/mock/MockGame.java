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
 * Fake game. It does NOT apply the rules (that is GameService's job): it allows moving to any square without a piece
 * of one's own, and whoever captures the king wins. The rival replies by advancing a pawn and, if it cannot, resigns.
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
    private final char[][] board = { // board[0] is rank 8; a dot is an empty square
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

    /** Uses the same lock as LiveGame (the listener), because it may arrive on another thread. */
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

    /** Each empty square is written as "1", so consecutive ones need not be counted. */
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
