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
 * Casos de uso de una partida en vivo: elegir casilla, mover, coronar, rendirse y salir.
 * Las reglas las aplica el servidor; aquí solo se guarda lo que se ve y lo que el usuario tiene seleccionado.
 * Los métodos son synchronized porque los clics y los avisos del servidor llegan por hilos distintos.
 */
public class LiveGame implements GameListener {
    /** Lo que la partida necesita de la pantalla. */
    public interface View {
        /** @param newMove true si alguien acaba de mover */
        void showState(boolean newMove);

        void showSelection();

        void showError(String message);

        /** No se ha podido entrar en la partida. */
        void showRejected(String message);
    }

    private final Rooms rooms;
    private final String roomCode;
    private View view;
    private GameConnection connection;

    private boolean joined;
    private boolean roomClosed;
    private Side mySide; // null si es espectador
    private GameState state;
    private Position position;
    private long stateReceivedAt;
    private String selected;
    private List<String> legalTargets = List.of();
    private String promotionTarget;

    /** @param roomCode código de la sala, o null si la partida se abre desde el histórico */
    public LiveGame(Rooms rooms, String roomCode) {
        this.rooms = rooms;
        this.roomCode = roomCode;
    }

    public synchronized void enter(LiveGames games, String gameId, View view) {
        this.view = view;
        this.connection = games.connect(gameId, this);
    }

    /** El usuario pulsa una casilla: si es un destino legal, mueve; si tiene una pieza suya, la selecciona. */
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
            promotionTarget = to; // falta saber en qué se corona: ver promote()
            view.showSelection();
        } else {
            connection.move(selected, to, null);
        }
    }

    private boolean isPromotion(String from, String to) {
        boolean pawn = Character.toUpperCase(position.pieceAt(from)) == 'P';
        return pawn && (to.endsWith("8") || to.endsWith("1"));
    }

    /** @param piece "Q", "R", "B" o "N" */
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

    // ---------- Avisos del servidor ----------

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
        if (!from.equals(selected)) return; // ya se ha elegido otra casilla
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
        onError("Se ha perdido la conexión con la partida.");
    }

    private void clearSelection() {
        selected = null;
        promotionTarget = null;
        legalTargets = List.of();
    }

    /** Tarea accesoria, en segundo plano: si falla, la partida sigue en pantalla. */
    private void closeRoomIfOver() {
        if (!state.over() || isSpectator() || roomCode == null || roomClosed) return;
        roomClosed = true;
        CompletableFuture.runAsync(() -> rooms.finish(roomCode));
    }

    // ---------- Lo que enseña la pantalla ----------

    public String roomCode() { return roomCode; }
    public synchronized GameState state() { return state; }
    public synchronized Position position() { return position; }
    public synchronized String selected() { return selected; }
    public synchronized List<String> legalTargets() { return legalTargets; }

    public synchronized boolean isSpectator() { return mySide == null; }
    public synchronized boolean isRunning() { return state != null && state.started() && !state.over(); }
    public synchronized boolean isMyTurn() { return isRunning() && state.turn() == mySide; }
    public synchronized boolean isPromoting() { return promotionTarget != null; }

    /** Color que se ve abajo. El espectador mira desde las blancas. */
    public synchronized Side bottomSide() { return isSpectator() ? Side.WHITE : mySide; }

    /** Segundos que le quedan a un color, descontando los pasados desde el último aviso del servidor. */
    public synchronized int secondsLeft(Side side) {
        double seconds = state.time(side);
        if (isRunning() && state.turn() == side) seconds -= (System.currentTimeMillis() - stateReceivedAt) / 1000.0;
        return (int) Math.ceil(Math.max(0, seconds));
    }
}
