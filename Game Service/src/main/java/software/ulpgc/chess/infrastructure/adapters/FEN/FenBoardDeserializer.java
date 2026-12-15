package software.ulpgc.chess.infrastructure.adapters.FEN;

import software.ulpgc.chess.architecture.domain.model.Board;
import software.ulpgc.chess.architecture.domain.model.Piece;
import software.ulpgc.chess.architecture.domain.model.Square;
import software.ulpgc.chess.architecture.ports.BoardDeserializer;

import java.util.HashMap;
import java.util.Map;

public class FenBoardDeserializer implements BoardDeserializer {

    private static final Map<Character, Piece> fen_pieces = Map.ofEntries(
            Map.entry('P', Piece.WhitePawn),
            Map.entry('N', Piece.WhiteKnight),
            Map.entry('B', Piece.WhiteBishop),
            Map.entry('R', Piece.WhiteRook),
            Map.entry('Q', Piece.WhiteQueen),
            Map.entry('K', Piece.WhiteKing),
            Map.entry('p', Piece.BlackPawn),
            Map.entry('n', Piece.BlackKnight),
            Map.entry('b', Piece.BlackBishop),
            Map.entry('r', Piece.BlackRook),
            Map.entry('q', Piece.BlackQueen),
            Map.entry('k', Piece.BlackKing)
    );

    @Override
    public Board deserialize(String value) {
        String piecePlacement = value.split(" ")[0];
        return deserialize(piecePlacement.split("/"));
    }

    private Board deserialize(String[] piecePlacement) {
        return new Board(piecesIn(piecePlacement));
    }

    private Map<Square, Piece> piecesIn(String[] ranks) {
        Map<Square, Piece> map = new HashMap<>();
        if (ranks.length != 8) throw new IllegalArgumentException("A FEN board must have 8 ranks. Received: " + ranks.length);
        int rankNumber = 8;
        for (String rank : ranks){
            map.putAll(piecesIn(rankNumber, rank.toCharArray()));
            rankNumber--;
        }
        return map;
    }

    private Map<Square, Piece> piecesIn(int rank, char[] rankChars) {
        Map<Square, Piece> map = new HashMap<>();
        int fileNumber = 1;
        for (char character : rankChars) {
            if(Character.isDigit(character)){
                fileNumber += Character.getNumericValue(character);
            } else {
                if (fileNumber > 8) throw new IllegalArgumentException("FEN rank with more than 8 squares: " + new String(rankChars));
                Square square = Square.of(fileNumber, rank);
                Piece piece = fen_pieces.get(character);
                if (piece == null) { throw new IllegalArgumentException("Invalid FEN character: " + character); }
                map.put(square, piece);
                fileNumber++;
            }
        }
        if (fileNumber != 9) throw new IllegalArgumentException("Each FEN rank must add up to 8 squares: " + new String(rankChars));
        return map;
    }
}
