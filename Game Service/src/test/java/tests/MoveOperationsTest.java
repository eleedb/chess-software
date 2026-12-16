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

/** Checking moves through the REST API and moving in live games, with the games stored in files. */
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

    private void bothPlayersJoin() {
        liveGames.join(GAME, "c-ana", "ana");
        liveGames.join(GAME, "c-bob", "bob");
    }

    private Operation.Output move(String participant, String from, String to, String promotion) {
        Operation.Input move = input(GAME, from, to, promotion);
        return new AddMoveOperation(liveGames).execute(key -> key.equals("participant") ? participant : move.get(key));
    }

    private void assertRejected(String participant, String from, String to, String reason) {
        List<String> before = moves();
        Operation.Output output = move(participant, from, to, null);
        assertThat(output.status()).isEqualTo(400);
        assertThat(output.body()).isEqualTo(Map.of("error", reason));
        assertThat(moves()).isEqualTo(before);
    }

    private Operation.Output check(String id, String from, String to) {
        return new CheckMoveOperation(games).execute(input(id, from, to, null));
    }

    private List<String> moves() {
        return games.load(GAME).orElseThrow().moves();
    }

    @Test void addsLegalMovesToTheGame() {
        bothPlayersJoin();
        assertThat(move("c-ana", "e2", "e4", null).status()).isEqualTo(200);
        assertThat(move("c-bob", "e7", "e5", null).status()).isEqualTo(200);
        assertThat(moves()).containsExactly("e2e4", "e7e5");
    }

    @Test void verifiesHowEachPieceMoves() {
        games.save(new StoredGame(GAME, List.of("e2e4", "e7e5", "d2d4", "d7d5", "a2a4", "a7a5", "h2h4", "h7h5"), null, null));
        bothPlayersJoin();
        assertRejected("c-ana", "c2", "c5", "Illegal move."); // pawn: three squares
        assertRejected("c-ana", "a1", "b3", "Illegal move."); // rook: not in a straight line
        assertRejected("c-ana", "b1", "b3", "Illegal move."); // knight: not in an L
        assertRejected("c-ana", "c1", "c3", "Illegal move."); // bishop: not diagonal
        assertRejected("c-ana", "d1", "e3", "Illegal move."); // queen: like a knight
        assertRejected("c-ana", "e1", "e3", "Illegal move."); // king: two squares
        assertRejected("c-ana", "a1", "a5", "Illegal move."); // rook: a piece is in the way
        assertThat(move("c-ana", "a1", "a3", null).status()).isEqualTo(200);
    }

    @Test void cannotLeaveTheOwnKingInCheck() {
        games.save(new StoredGame(GAME, List.of("e2e4", "e7e5", "d2d4", "f8b4"), null, null));
        bothPlayersJoin();
        assertRejected("c-ana", "a2", "a3", "Illegal move.");
        assertThat(move("c-ana", "c2", "c3", null).status()).isEqualTo(200);
    }

    @Test void promotesToTheChosenPiece() {
        games.save(new StoredGame(GAME, List.of("a2a4", "b7b5", "a4b5", "a7a6", "b5a6", "c8b7", "a6b7", "h7h6"), null, null));
        bothPlayersJoin();
        assertThat(move("c-ana", "b7", "a8", "N").status()).isEqualTo(200);
        assertThat(moves()).endsWith("b7a8n");
    }

    @Test void verifiesWhoMovesAndWhen() {
        liveGames.join(GAME, "c-ana", "ana");
        assertRejected("c-ana", "e2", "e4", "Waiting for the rival to connect.");
        liveGames.join(GAME, "c-bob", "bob");
        liveGames.join(GAME, "c-eva", "eva");
        assertRejected("c-bob", "e7", "e5", "It is not your turn.");
        assertRejected("c-eva", "e2", "e4", "Spectators cannot move.");
        liveGames.resign(GAME, "c-bob");
        assertRejected("c-ana", "e2", "e4", "The game is over.");
    }

    @Test void rejectsMovesThatCannotBeRead() {
        bothPlayersJoin();
        assertThat(move("c-ana", "e2", "z9", null).status()).isEqualTo(400);
        assertThat(move("c-ana", "e2", null, null).status()).isEqualTo(400);
        assertThat(move("c-ana", "e2", "e4", "x").status()).isEqualTo(400);
        assertThat(moves()).isEmpty();
    }

    @Test void retrieveRejectsInvalidIds() {
        assertThat(retrieve().execute(key -> "not-a-uuid").status()).isEqualTo(400);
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
        assertThat(check("not-a-uuid", "e2", "e4").status()).isEqualTo(400);
        assertThat(check("99999999-2222-3333-4444-555555555555", "e2", "e4").status()).isEqualTo(404);
    }

    private RetrieveGameOperation retrieve() {
        return new RetrieveGameOperation(games, new PgnGameSerializer(
                new FenPositionSerializer(new FenBoardSerializer(), new FenStateSerializer())));
    }

    private Operation.Output pgn(String date) {
        Map<String, String> input = Map.of("id", GAME, "format", "pgn", "white", "ana \"the queen\"", "black", "bea", "date", date);
        return retrieve().execute(input::get);
    }

    @Test void givesThePgnWithPlayersDateAndResult() {
        games.save(new StoredGame(GAME, List.of("e2e4", "e7e5", "g1f3"), EndReason.TIMEOUT, Color.BLACK));
        assertThat(((Map<?, ?>) pgn("2026-12-15").body()).get("pgn")).isEqualTo("""
                [Event "?"]
                [Site "?"]
                [Date "2026.12.15"]
                [Round "?"]
                [White "ana \\"the queen\\""]
                [Black "bea"]
                [Result "0-1"]
                [Termination "time forfeit"]

                1. e4 e5 2. Nf3 0-1
                """);
    }

    @Test void theFormatIsOptionalAndTheDateMustBeValid() {
        assertThat(retrieve().execute(Map.of("id", GAME)::get).body()).isEqualTo(StoredGame.empty(GAME));
        assertThat(pgn("yesterday").status()).isEqualTo(400);
    }
}
