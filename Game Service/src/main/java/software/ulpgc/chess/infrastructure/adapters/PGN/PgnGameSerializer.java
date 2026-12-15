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
 * Escribe una partida en PGN: las cabeceras y las jugadas en notación algebraica ("1. e4 e5 2. Nf3").
 * Los datos que no se conocen van como "?", que es lo que pide el estándar.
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
        return serialize(game, resultOf(game), "", null, null, null);
    }

    @Override
    public String serialize(StoredGame stored, String white, String black, LocalDate date) {
        Game game = stored.replay();
        if (!stored.endedOffBoard()) return serialize(game, resultOf(game), "", white, black, date);
        return serialize(game, resultOf(stored.winner()), header("Termination", terminationOf(stored.endReason())), white, black, date);
    }

    private String serialize(Game game, String result, String termination, String white, String black, LocalDate date) {
        String headers = header("Event", "?") + header("Site", "?")
                + header("Date", date == null ? "????.??.??" : DATE.format(date)) + header("Round", "?")
                + header("White", white) + header("Black", black) + header("Result", result)
                + startingPositionOf(game) + termination;
        return headers + "\n" + wrapped(moveText(game, result)) + "\n";
    }

    private String startingPositionOf(Game game) {
        if (game.startingPosition().equals(Position.initial())) return "";
        return header("SetUp", "1") + header("FEN", positionSerializer.serialize(game.startingPosition()));
    }

    /** Los nombres los escriben los usuarios: las comillas y las barras se escapan, como pide el estándar. */
    private static String header(String name, String value) {
        String text = value == null || value.isBlank() ? "?" : value.replaceAll("\\p{Cntrl}", " ");
        return "[" + name + " \"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\"]\n";
    }

    private static String terminationOf(EndReason reason) {
        return switch (reason) {
            case RESIGNED -> "normal";
            case ABANDONED -> "abandoned";
            case TIMEOUT -> "time forfeit";
        };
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

    /** Vuelve a jugar la partida, porque cada jugada se escribe según la posición en la que se hizo. */
    private static List<String> moveText(Game game, String result) {
        List<String> words = new ArrayList<>();
        Game replay = new Game(game.startingPosition());
        for (Move move : game) {
            int number = replay.position().state().fullMoveNumber();
            if (replay.turn() == Color.WHITE) words.add(number + ".");
            else if (words.isEmpty()) words.add(number + "...");
            String text = textOf(move, replay);
            replay = new MoveAction(replay).execute(move);
            words.add(text + checkMark(replay));
        }
        words.add(result);
        return words;
    }

    private static String textOf(Move move, Game game) {
        Board board = game.board();
        if (board.isCastling(move)) return move.to().file() == File.G ? "O-O" : "O-O-O";
        PieceType type = board.pieceAt(move.from()).type();
        if (type == PieceType.PAWN) return pawnText(move);
        String capture = board.pieceAt(move.to()) == null ? "" : "x";
        return letterOf(type) + originOf(move, game) + capture + move.to().notation();
    }

    private static String pawnText(Move move) {
        String capture = move.isDiagonal() ? move.from().file().symbol() + "x" : "";
        boolean promotes = move.to().rank() == Rank.R1 || move.to().rank() == Rank.R8;
        String promotion = promotes ? "=" + letterOf(move.promotion() == null ? PieceType.QUEEN : move.promotion()) : "";
        return capture + move.to().notation() + promotion;
    }

    /** Si otra pieza igual puede ir a la misma casilla, hay que decir cuál se mueve: por columna, por fila o por ambas. */
    private static String originOf(Move move, Game game) {
        Board board = game.board();
        Square from = move.from();
        GameReferee referee = new GameReferee(game);
        List<Square> rivals = board.pieces().keySet().stream()
                .filter(square -> !square.equals(from) && board.pieceAt(square) == board.pieceAt(from))
                .filter(square -> referee.legalTargets(square).contains(move.to()))
                .toList();
        if (rivals.isEmpty()) return "";
        if (rivals.stream().noneMatch(square -> square.file() == from.file())) return "" + from.file().symbol();
        if (rivals.stream().noneMatch(square -> square.rank() == from.rank())) return "" + from.rank().symbol();
        return from.notation();
    }

    private static char letterOf(PieceType type) {
        return Character.toUpperCase(type.symbol());
    }

    private static String checkMark(Game game) {
        GameReferee referee = new GameReferee(game);
        if (referee.status() == GameStatus.CHECKMATE) return "#";
        return referee.isInCheck() ? "+" : "";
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
