package software.ulpgc.chess.infrastructure.adapters.FEN;

import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.ports.BoardSerializer;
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
        return serialize(sb, board);
    }

    private String serialize(StringBuilder sb, Board board) {
        for (int i = 0; i < Rank.values().length; i++) {
            sb.append(serializeRank(board, Rank.values()[7-i]));
            addBar(sb, i);
        }
        return sb.toString();
    }

    private void addBar(StringBuilder sb, int i) {
        if (i < Rank.values().length - 1){sb.append('/');}
    }

    private String serializeRank(Board board, Rank rank) {
        StringBuilder rankSb = new StringBuilder();
        int emptyCount = 0;

        emptyCount = serializeFile(board, rank, emptyCount, rankSb);

        if (emptyCount > 0) rankSb.append(emptyCount);

        return rankSb.toString();
    }

    private static int serializeFile(Board board, Rank rank, int emptyCount, StringBuilder rankSb) {
        for (File file : File.values()) {
            Piece piece = board.pieceAt(new Square(file, rank));

            emptyCount = serializePiece(emptyCount, rankSb, piece);
        }
        return emptyCount;
    }

    private static int serializePiece(int emptyCount, StringBuilder rankSb, Piece piece) {
        if (piece == null) {
            emptyCount++;
        } else {
            if (emptyCount > 0) {
                emptyCount = resetCount(emptyCount, rankSb);
            }
            rankSb.append(piece_to_fen.get(piece));
        }
        return emptyCount;
    }

    private static int resetCount(int emptyCount, StringBuilder rankSb) {
        rankSb.append(emptyCount);
        return 0;
    }
}
