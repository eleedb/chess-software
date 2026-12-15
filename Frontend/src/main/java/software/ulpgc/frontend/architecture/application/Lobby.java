package software.ulpgc.frontend.architecture.application;

import software.ulpgc.frontend.architecture.exception.BackendException;
import software.ulpgc.frontend.architecture.exception.NotFoundException;
import software.ulpgc.frontend.architecture.model.Match;
import software.ulpgc.frontend.architecture.model.PlayedGame;
import software.ulpgc.frontend.architecture.model.Room;
import software.ulpgc.frontend.architecture.ports.Rooms;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Use cases before the game: creating a room, waiting for the rival, joining, watching and viewing the history. */
public class Lobby {
    private final Rooms rooms;
    private final PlayerNames names;

    public Lobby(Rooms rooms, PlayerNames names) {
        this.rooms = rooms;
        this.names = names;
    }

    /** Returns the code of the new room. */
    public String openRoom() {
        return rooms.open().code();
    }

    /** The game that has started in the room, or empty if the rival has not joined yet. */
    public Optional<String> startedGame(String code) {
        Room room = rooms.find(code);
        if (room.matchId() == null) return Optional.empty();
        return Optional.of(rooms.match(room.matchId()).gameId());
    }

    public void closeRoom(String code) {
        rooms.finish(code);
    }

    /** Enters the room as a player. Returns the game id. */
    public String join(String code) {
        return rooms.join(valid(code)).gameId();
    }

    /** Enters the room as a spectator. Returns the game id. */
    public String watch(String code) {
        return startedGame(valid(code))
                .orElseThrow(() -> new BackendException("The game in that room has not started yet."));
    }

    /** The user's games, from newest to oldest. */
    public List<PlayedGame> gamesOf(String userId) {
        return rooms.matchesOf(userId).stream()
                .map(match -> playedGame(match, userId))
                .sorted(Comparator.comparing(PlayedGame::createdAt).reversed())
                .toList();
    }

    /** The PGN of one of the user's games. */
    public String pgnOf(String userId, String gameId) {
        Match match = rooms.matchesOf(userId).stream()
                .filter(m -> m.gameId().equals(gameId))
                .findFirst().orElseThrow(() -> new NotFoundException("Game not found."));
        LocalDate date = LocalDate.ofInstant(Instant.parse(match.createdAt()), ZoneId.systemDefault());
        return rooms.pgnOf(gameId, names.of(match.whitePlayerId()), names.of(match.blackPlayerId()), date);
    }

    private PlayedGame playedGame(Match match, String userId) {
        return new PlayedGame(match.gameId(), names.of(match.rivalOf(userId)), match.sideOf(userId),
                Instant.parse(match.createdAt()));
    }

    /** Codes are upper case and have 4 characters. */
    public static String valid(String code) {
        String clean = code.trim().toUpperCase();
        if (clean.length() != 4) throw new BackendException("Enter a 4-character code.");
        return clean;
    }
}
