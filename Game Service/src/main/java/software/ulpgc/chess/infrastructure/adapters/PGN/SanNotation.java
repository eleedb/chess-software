package software.ulpgc.chess.infrastructure.adapters.PGN;

import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;

import java.util.List;

/** Writes a move in standard algebraic notation ("Nbxd7+", "O-O", "exd8=Q#"), according to the position in which it is made. */
public class SanNotation {

    private SanNotation() {}

    public static String of(Move move, Game before) {
        return textOf(move, before) + checkMark(new MoveAction(before).execute(move));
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

    /** If another identical piece can reach the same square, the moving one must be specified: by file, by rank or by both. */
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
}
