package tests;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.application.LiveGameService;
import software.ulpgc.chess.architecture.domain.live.EndReason;
import software.ulpgc.chess.architecture.domain.live.LiveGame;
import software.ulpgc.chess.architecture.domain.live.Players;
import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.operations.AddMoveOperation;
import software.ulpgc.chess.architecture.operations.CheckMoveOperation;
import software.ulpgc.chess.architecture.operations.RetrieveGameOperation;
import software.ulpgc.chess.architecture.ports.LiveGameNotifier;
import software.ulpgc.chess.infrastructure.adapters.FEN.*;
import software.ulpgc.chess.infrastructure.adapters.PGN.PgnGameSerializer;
import software.ulpgc.chess.infrastructure.adapters.persistence.FileGameRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Comprobar jugadas y mover por la API REST sobre partidas guardadas en ficheros. */
class MoveOperationsTest {
    private static final String GAME = "11111111-2222-3333-4444-555555555555";
    @TempDir Path folder;
    private FileGameRepository games;
    private LiveGameService liveGames;

    @BeforeEach void setUp() {
        games = new FileGameRepository(folder);
        games.save(StoredGame.empty(GAME));
        LiveGameNotifier silent = new LiveGameNotifier() {
            public void joined(String participant, Optional<Color> color) {}
            public void stateChanged(LiveGame game) {}
        };
        liveGames = new LiveGameService(games, id -> Optional.of(new Players("ana", "bob")), Optional::of, silent, 300);
    }

    private static Operation.Input input(String id, String from, String to, String promotion) {
        Map<String, String> input = new HashMap<>();
        input.put("id", id);
        input.put("from", from);
        input.put("to", to);
        input.put("promotion", promotion);
        return input::get;
    }

    private int move(String id, String from, String to, String promotion) {
        return new AddMoveOperation(liveGames).execute(input(id, from, to, promotion)).status();
    }

    private Operation.Output check(String id, String from, String to) {
        return new CheckMoveOperation(games).execute(input(id, from, to, null));
    }

    private List<String> moves() {
        return games.load(GAME).orElseThrow().moves();
    }

    @Test void addsLegalMovesToTheStoredGame() {
        assertThat(move(GAME, "e2", "e4", null)).isEqualTo(200);
        assertThat(move(GAME, "e7", "e5", null)).isEqualTo(200);
        assertThat(moves()).containsExactly("e2e4", "e7e5");
    }

    @Test void rejectsInvalidRequestsWithoutChangingTheGame() {
        assertThat(move(GAME, "e2", "e5", null)).isEqualTo(400);
        assertThat(move(GAME, "e2", "z9", null)).isEqualTo(400);
        assertThat(move(GAME, "e2", null, null)).isEqualTo(400);
        assertThat(move("no-es-un-uuid", "e2", "e4", null)).isEqualTo(400);
        assertThat(move("99999999-2222-3333-4444-555555555555", "e2", "e4", null)).isEqualTo(404);
        assertThat(moves()).isEmpty();
    }

    @Test void rejectsGamesBeingPlayedLiveOrAlreadyOver() {
        liveGames.join(GAME, "c-ana", "ana");
        assertThat(move(GAME, "e2", "e4", null)).isEqualTo(409);
        liveGames.leave(GAME, "c-ana");
        games.save(new StoredGame(GAME, List.of(), EndReason.RESIGNED, Color.WHITE));
        assertThat(move(GAME, "e2", "e4", null)).isEqualTo(400);
    }

    @Test void retrieveRejectsInvalidIds() {
        assertThat(retrieve().execute(key -> "no-es-un-uuid").status()).isEqualTo(400);
    }

    @Test void stillReadsGamesSavedInASingleFolder() throws IOException {
        String old = "22222222-2222-3333-4444-555555555555";
        Files.writeString(folder.resolve(old + ".json"), "{\"id\":\"" + old + "\",\"moves\":[\"e2e4\"]}");
        assertThat(games.load(old).orElseThrow().moves()).containsExactly("e2e4");
        assertThat(folder.resolve("111/111111/11111111-/" + GAME + ".json")).exists();
    }

    @Test void checksMovesWithoutSavingThem() {
        assertThat(check(GAME, "e2", "e4").body()).isEqualTo(Map.of("legal", true));
        assertThat(check(GAME, "e2", "e5").body()).isEqualTo(Map.of("legal", false));
        assertThat(moves()).isEmpty();
    }

    @Test void noMoveIsLegalWhenTheGameIsOver() {
        games.save(new StoredGame(GAME, List.of(), EndReason.RESIGNED, Color.WHITE));
        assertThat(check(GAME, "e2", "e4").body()).isEqualTo(Map.of("legal", false));
        games.save(new StoredGame(GAME, List.of("f2f3", "e7e5", "g2g4", "d8h4"), null, null));
        assertThat(check(GAME, "a2", "a3").body()).isEqualTo(Map.of("legal", false));
    }

    @Test void checkRejectsInvalidRequests() {
        assertThat(check(GAME, "e2", "z9").status()).isEqualTo(400);
        assertThat(check(GAME, "e2", null).status()).isEqualTo(400);
        assertThat(check("no-es-un-uuid", "e2", "e4").status()).isEqualTo(400);
        assertThat(check("99999999-2222-3333-4444-555555555555", "e2", "e4").status()).isEqualTo(404);
    }

    private RetrieveGameOperation retrieve() {
        return new RetrieveGameOperation(games, new PgnGameSerializer(
                new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer())));
    }

    private Operation.Output pgn(String date) {
        Map<String, String> input = Map.of("id", GAME, "format", "pgn", "white", "ana \"la reina\"", "black", "bea", "date", date);
        return retrieve().execute(input::get);
    }

    @Test void givesThePgnWithPlayersDateAndResult() {
        games.save(new StoredGame(GAME, List.of("e2e4", "e7e5", "g1f3"), EndReason.TIMEOUT, Color.BLACK));
        assertThat(((Map<?, ?>) pgn("2026-12-15").body()).get("pgn")).isEqualTo("""
                [Event "?"]
                [Site "?"]
                [Date "2026.12.15"]
                [Round "?"]
                [White "ana \\"la reina\\""]
                [Black "bea"]
                [Result "0-1"]
                [Termination "time forfeit"]

                1. e4 e5 2. Nf3 0-1
                """);
    }

    @Test void theFormatIsOptionalAndTheDateMustBeValid() {
        assertThat(retrieve().execute(Map.of("id", GAME)::get).body()).isEqualTo(StoredGame.empty(GAME));
        assertThat(pgn("ayer").status()).isEqualTo(400);
    }
}
