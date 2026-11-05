package software.ulpgc.chess.architecture.domain.model;

import software.ulpgc.chess.architecture.domain.exception.RoomFullException;

public class Room {
    private final String id;
    private final String code; // Código sencillo que el usuario comparte (ej: "A7X2")
    private final String hostPlayerId;
    private String guestPlayerId;
    private RoomStatus status;
    private Game game;

    public Room(String id, String code, String hostPlayerId) {
        this.id = id;
        this.code = code;
        this.hostPlayerId = hostPlayerId;
        this.status = RoomStatus.WAITING;
    }

    /**
     * Un segundo jugador se une a la sala.
     * se inicia automáticamente la partida.
     */
    public void joinPlayer(String playerId) throws RoomFullException {
        if (status != RoomStatus.WAITING) {
            throw new RoomFullException("La sala " + code + " ya está llena o ha finalizado.");
        }

        this.guestPlayerId = playerId;
        this.status = RoomStatus.PLAYING;

        // Crear el tablero inicial y la partida de ajedrez
        Board initialBoard = Board.initial();
        // El host juega con Blancas, el invitado con Negras
        this.game = new Game(this.id, initialBoard, State.initial());
    }

    public void finishGame() {
        this.status = RoomStatus.FINISHED;
    }

    // Getters de dominio
    public String getId() { return id; }
    public String getCode() { return code; }
    public String getHostPlayerId() { return hostPlayerId; }
    public String getGuestPlayerId() { return guestPlayerId; }
    public RoomStatus getStatus() { return status; }
    public Game getGame() { return game; }
}