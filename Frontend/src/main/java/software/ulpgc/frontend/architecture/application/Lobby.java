package software.ulpgc.frontend.architecture.application;

import software.ulpgc.frontend.architecture.exception.BackendException;
import software.ulpgc.frontend.architecture.model.Match;
import software.ulpgc.frontend.architecture.model.PlayedGame;
import software.ulpgc.frontend.architecture.model.Room;
import software.ulpgc.frontend.architecture.ports.Rooms;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Casos de uso previos a la partida: crear sala, esperar al rival, unirse, mirar y ver el histórico. */
public class Lobby {
    private final Rooms rooms;
    private final PlayerNames names;

    public Lobby(Rooms rooms, PlayerNames names) {
        this.rooms = rooms;
        this.names = names;
    }

    /** Devuelve el código de la sala nueva. */
    public String openRoom() {
        return rooms.open().code();
    }

    /** La partida que ha empezado en la sala, o vacío si aún no ha entrado el rival. */
    public Optional<String> startedGame(String code) {
        Room room = rooms.find(code);
        if (room.matchId() == null) return Optional.empty();
        return Optional.of(rooms.match(room.matchId()).gameId());
    }

    public void closeRoom(String code) {
        rooms.finish(code);
    }

    /** Entra en la sala como jugador. Devuelve el id de la partida. */
    public String join(String code) {
        return rooms.join(valid(code)).gameId();
    }

    /** Entra en la sala como espectador. Devuelve el id de la partida. */
    public String watch(String code) {
        return startedGame(valid(code))
                .orElseThrow(() -> new BackendException("La partida de esa sala aún no ha empezado."));
    }

    /** Las partidas del usuario, de la más reciente a la más antigua. */
    public List<PlayedGame> gamesOf(String userId) {
        return rooms.matchesOf(userId).stream()
                .map(match -> playedGame(match, userId))
                .sorted(Comparator.comparing(PlayedGame::createdAt).reversed())
                .toList();
    }

    private PlayedGame playedGame(Match match, String userId) {
        return new PlayedGame(match.gameId(), names.of(match.rivalOf(userId)), match.sideOf(userId),
                Instant.parse(match.createdAt()));
    }

    /** Los códigos se escriben en mayúsculas y tienen 4 caracteres. */
    public static String valid(String code) {
        String clean = code.trim().toUpperCase();
        if (clean.length() != 4) throw new BackendException("Introduce un código de 4 caracteres.");
        return clean;
    }
}
