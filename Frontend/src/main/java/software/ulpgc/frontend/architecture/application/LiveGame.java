package software.ulpgc.frontend.architecture.application;

import software.ulpgc.frontend.architecture.model.GameState;
import software.ulpgc.frontend.architecture.model.Position;
import software.ulpgc.frontend.architecture.model.Side;
import software.ulpgc.frontend.architecture.ports.GameConnection;
import software.ulpgc.frontend.architecture.ports.GameListener;
import software.ulpgc.frontend.architecture.ports.LiveGames;
import software.ulpgc.frontend.architecture.ports.Rooms;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Use cases of a live game: selecting a square, moving, promoting, resigning and leaving.
 * The server applies the rules; this class only keeps what is on screen and what the user has selected.
 * The methods are synchronized because clicks and server notifications arrive on different threads.
 */
public class LiveGame implements GameListener {
    /** What the game needs from the screen. */
    public interface View {
        /** @param newMove true if someone has just moved */
        void showState(boolean newMove);

        void showSelection();

        void showError(String message);

        /** The game could not be joined. */
        void showRejected(String message);
    }

    private final Rooms rooms;
    private final String roomCode;
    private View view;
    private GameConnection connection;

    private boolean joined;
    private boolean roomClosed;
    private Side mySide; // null for a spectator
    private GameState state;
    private Position position;
    private long stateReceivedAt;
    private String selected;
    private List<String> legalTargets = List.of();
    private String promotionTarget;

    /** @param roomCode the room code, or null if the game is opened from the history */
    public LiveGame(Rooms rooms, String roomCode) {
        this.rooms = rooms;
        this.roomCode = roomCode;
    }

    public synchronized void enter(LiveGames games, String gameId, View view) {
        this.view = view;
        this.connection = games.connect(gameId, this);
    }

    /** The user clicks a square: if it is a legal target, moves; if it holds one of their pieces, selects it. */
    public synchronized void select(String square) {
        if (!isMyTurn()) return;
        if (legalTargets.contains(square)) {
            moveTo(square);
            return;
        }
        clearSelection();
        if (position.hasPieceOf(mySide, square)) {
            selected = square;
            connection.askLegalMoves(square);
        }
        view.showSelection();
    }

    private void moveTo(String to) {
        if (isPromotion(selected, to)) {
            promotionTarget = to; // the promotion piece is still unknown: see promote()
            view.showSelection();
        } else {
            connection.move(selected, to, null);
        }
    }

    private boolean isPromotion(String from, String to) {
        boolean pawn = Character.toUpperCase(position.pieceAt(from)) == 'P';
        return pawn && (to.endsWith("8") || to.endsWith("1"));
    }

    /** @param piece "Q", "R", "B" or "N" */
    public synchronized void promote(String piece) {
        if (!isPromoting()) return;
        connection.move(selected, promotionTarget, piece);
        promotionTarget = null;
        view.showSelection();
    }

    public synchronized void resign() {
        if (isRunning() && !isSpectator()) connection.resign();
    }

    public synchronized void leave() {
        connection.close();
    }

    // ---------- Server notifications ----------

    @Override
    public synchronized void onJoined(Side side) {
        joined = true;
        mySide = side;
    }

    @Override
    public synchronized void onState(GameState newState) {
        boolean newMove = state != null && newState.history().size() > state.history().size();
        state = newState;
        position = new Position(newState.fen());
        stateReceivedAt = System.currentTimeMillis();
        clearSelection();
        closeRoomIfOver();
        view.showState(newMove);
    }

    @Override
    public synchronized void onLegalMoves(String from, List<String> targets) {
        if (!from.equals(selected)) return; // another square has been selected since
        legalTargets = targets;
        view.showSelection();
    }

    @Override
    public synchronized void onError(String message) {
        if (joined) view.showError(message);
        else view.showRejected(message);
    }

    @Override
    public void onDisconnected() {
        onError("The connection to the game has been lost.");
    }

    private void clearSelection() {
        selected = null;
        promotionTarget = null;
        legalTargets = List.of();
    }

    /** Secondary task, in the background: if it fails, the game stays on screen. */
    private void closeRoomIfOver() {
        if (!state.over() || isSpectator() || roomCode == null || roomClosed) return;
        roomClosed = true;
        CompletableFuture.runAsync(() -> rooms.finish(roomCode));
    }

    // ---------- What the screen shows ----------

    public String roomCode() { return roomCode; }
    public synchronized GameState state() { return state; }
    public synchronized Position position() { return position; }
    public synchronized String selected() { return selected; }
    public synchronized List<String> legalTargets() { return legalTargets; }

    public synchronized boolean isSpectator() { return mySide == null; }
    public synchronized boolean isRunning() { return state != null && state.started() && !state.over(); }
    public synchronized boolean isMyTurn() { return isRunning() && state.turn() == mySide; }
    public synchronized boolean isPromoting() { return promotionTarget != null; }

    /** The color shown at the bottom. Spectators watch from White's side. */
    public synchronized Side bottomSide() { return isSpectator() ? Side.WHITE : mySide; }

    /** Seconds a color has left, minus those elapsed since the last server notification. */
    public synchronized int secondsLeft(Side side) {
        double seconds = state.time(side);
        if (isRunning() && state.turn() == side) seconds -= (System.currentTimeMillis() - stateReceivedAt) / 1000.0;
        return (int) Math.ceil(Math.max(0, seconds));
    }
}
