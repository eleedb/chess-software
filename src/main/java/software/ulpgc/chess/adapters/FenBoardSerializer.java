package software.ulpgc.chess.adapters;

import software.ulpgc.chess.domain.model.Board;
import software.ulpgc.chess.domain.model.Piece;
import software.ulpgc.chess.domain.model.Square;
import software.ulpgc.chess.ports.BoardSerializer;
import java.util.Map;

public class FenBoardSerializer implements BoardSerializer {

    private static final Map<Piece, Character> piece_to_fen = Map.ofEntries(
            Map.entry(Piece.WhitePawn, 'P'),
            Map.entry(Piece.WhiteKnight, 'N'),
            Map.entry(Piece.WhiteBishop, 'B'),
            Map.entry(Piece.WhiteRook, 'R'),
            Map.entry(Piece.WhiteQueen, 'Q'),
            Map.entry(Piece.WhiteKing, 'K'),
            Map.entry(Piece.BlackPawn, 'p'),
            Map.entry(Piece.BlackKnight, 'n'),
            Map.entry(Piece.BlackBishop, 'b'),
            Map.entry(Piece.BlackRook, 'r'),
            Map.entry(Piece.BlackQueen, 'q'),
            Map.entry(Piece.BlackKing, 'k')
    );

    @Override
    public String serialize(Board board) {
        StringBuilder sb = new StringBuilder();
        return serialize(sb);
    }

    private String serialize(StringBuilder sb) {
        return null;
    }
}
