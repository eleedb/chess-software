package software.ulpgc.match.architecture.domain.service;

import software.ulpgc.match.architecture.model.Match;
import software.ulpgc.match.architecture.ports.GameGateway;
import software.ulpgc.match.architecture.ports.MatchRepository;
import software.ulpgc.match.architecture.ports.PlayerGateway;

import java.time.Clock;
import java.util.UUID;

/**
 * Crea un Match entre dos usuarios: los registra como jugadores, crea la partida en GameService
 * y guarda la relación. Lo comparten la creación directa de partidas y la unión a una sala.
 *
 * @throws software.ulpgc.match.architecture.domain.exception.InvalidMatchException si los jugadores no son válidos
 * @throws software.ulpgc.match.architecture.domain.exception.PlayerNotEligibleException si un usuario no existe
 * @throws software.ulpgc.match.architecture.domain.exception.ServiceUnavailableException si falla otro servicio
 */
public class MatchMaker {
    private final MatchRepository matches;
    private final PlayerGateway players;
    private final GameGateway games;
    private final Clock clock;

    public MatchMaker(MatchRepository matches, PlayerGateway players, GameGateway games, Clock clock) {
        this.matches = matches;
        this.players = players;
        this.games = games;
        this.clock = clock;
    }

    public Match create(String whitePlayerId, String blackPlayerId) {
        Match.checkPlayers(whitePlayerId, blackPlayerId); // validamos antes de llamar a otros servicios
        players.ensurePlayer(whitePlayerId);
        players.ensurePlayer(blackPlayerId);
        String gameId = games.createGame();

        Match match = new Match(UUID.randomUUID().toString(), whitePlayerId, blackPlayerId, gameId, clock.instant());
        matches.save(match);
        return match;
    }
}
