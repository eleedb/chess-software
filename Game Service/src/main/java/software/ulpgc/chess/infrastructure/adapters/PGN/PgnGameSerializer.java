package software.ulpgc.chess.infrastructure.adapters.PGN;

import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.live.EndReason;
import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;
import software.ulpgc.chess.architecture.ports.GameSerializer;
import software.ulpgc.chess.architecture.ports.PositionSerializer;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Writes a game in PGN: the headers and the moves in algebraic notation ("1. e4 e5 2. Nf3").
 * Unknown details are written as "?", as the standard requires.
 */
public class PgnGameSerializer implements GameSerializer {
    private static final int MAX_LINE_LENGTH = 80;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    private final PositionSerializer positionSerializer;

    public PgnGameSerializer(PositionSerializer positionSerializer) {
        this.positionSerializer = positionSerializer;
    }

    @Override
    public String serialize(Game game) {
        return serialize(game, resultOf(game), null, null, null, null);
    }

    @Override
    public String serialize(StoredGame stored, String white, String black, LocalDate date) {
        Game game = stored.replay();
        String result = stored.endedOffBoard() ? resultOf(stored.winner()) : resultOf(game);
        return serialize(game, result, stored.endReason(), white, black, date);
    }

    /** endReason is null when the game did not end by resignation, abandonment or timeout. */
    private String serialize(Game game, String result, EndReason endReason, String white, String black, LocalDate date) {
        String headers = header("Event", "?") + header("Site", "?")
                + header("Date", date == null ? "????.??.??" : DATE.format(date)) + header("Round", "?")
                + header("White", white) + header("Black", black) + header("Result", result)
                + startingPositionOf(game) + terminationOf(endReason);
        return headers + "\n" + wrapped(moveText(game, result)) + "\n";
    }

    private String startingPositionOf(Game game) {
        if (game.startingPosition().equals(Position.initial())) return "";
        return header("SetUp", "1") + header("FEN", positionSerializer.serialize(game.startingPosition()));
    }

    /** Users write the names: quotes and backslashes are escaped, as the standard requires. */
    private static String header(String name, String value) {
        String text = value == null || value.isBlank() ? "?" : value.replaceAll("\\p{Cntrl}", " ");
        return "[" + name + " \"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"]\n";
    }

    private static String terminationOf(EndReason reason) {
        if (reason == null) return "";
        return header("Termination", switch (reason) {
            case RESIGNED -> "normal";
            case ABANDONED -> "abandoned";
            case TIMEOUT -> "time forfeit";
        });
    }

    private static String resultOf(Color winner) {
        if (winner == null) return "*";
        return winner == Color.WHITE ? "1-0" : "0-1";
    }

    private static String resultOf(Game game) {
        return switch (new GameReferee(game).status()) {
            case ONGOING -> "*";
            case CHECKMATE -> resultOf(game.turn().opposite());
            default -> "1/2-1/2";
        };
    }

    /** Replays the game, because each move is written according to the position in which it was made. */
    private static List<String> moveText(Game game, String result) {
        List<String> words = new ArrayList<>();
        Game replay = new Game(game.startingPosition());
        for (Move move : game) {
            int number = replay.position().state().fullMoveNumber();
            if (replay.turn() == Color.WHITE) words.add(number + ".");
            else if (words.isEmpty()) words.add(number + "...");
            words.add(SanNotation.of(move, replay));
            replay = new MoveAction(replay).execute(move);
        }
        words.add(result);
        return words;
    }

    private static String wrapped(List<String> words) {
        StringBuilder text = new StringBuilder();
        int lineLength = 0;
        for (String word : words) {
            if (lineLength > 0 && lineLength + 1 + word.length() >= MAX_LINE_LENGTH) {
                text.append('\n');
                lineLength = 0;
            } else if (lineLength > 0) {
                text.append(' ');
                lineLength++;
            }
            text.append(word);
            lineLength += word.length();
        }
        return text.toString();
    }
}
