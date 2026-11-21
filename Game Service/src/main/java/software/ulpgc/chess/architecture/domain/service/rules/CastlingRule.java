package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.*;

public class CastlingRule implements Rule {
    private final MoveValidator engine;
    private final Board board;
    private final State state;

    public CastlingRule(MoveValidator engine) {
        this.engine = engine;
        this.board = engine.getBoard();
        this.state = engine.getState();
    }

    @Override
    public boolean checkRule(Move move) {
        Piece piece = board.pieceAt(move.squareFrom());
        // Si no es un rey intentando enrocar, esta regla no opina: aprueba.
        if (piece == null || piece.type() != PieceType.KING || !isCastlingAttempt(move)) return true;

        Color color = piece.color();
        Rank home = color == Color.WHITE ? Rank.R1 : Rank.R8;
        if (!move.squareFrom().equals(new Square(File.E, home))) return false;

        File toFile = move.squareTo().file();
        if (toFile != File.G && toFile != File.C) return false;
        boolean kingside = toFile == File.G;

        Piece rook = board.pieceAt(new Square(kingside ? File.H : File.A, home));
        if (rook == null || rook.type() != PieceType.ROOK || rook.color() != color) return false;
        if (!hasCastlingRight(color, kingside)) return false;
        if (!isPathClear(home, kingside)) return false;

        Color enemy = MoveValidator.opposite(color);
        Square pass = new Square(kingside ? File.F : File.D, home);
        return !engine.isInCheck(board, color)
                && !engine.isSquareAttacked(board, pass, enemy)
                && !engine.isSquareAttacked(board, move.squareTo(), enemy);
    }

    private boolean isCastlingAttempt(Move m) {
        return Math.abs(m.squareTo().file().value() - m.squareFrom().file().value()) == 2
                && m.squareFrom().rank() == m.squareTo().rank();
    }

    private boolean hasCastlingRight(Color color, boolean kingside) {
        return color == Color.WHITE
                ? (kingside ? state.whiteCanCastleKingSide() : state.whiteCanCastleQueenSide())
                : (kingside ? state.blackCanCastleKingSide() : state.blackCanCastleQueenSide());
    }

    private boolean isPathClear(Rank rank, boolean kingside) {
        File[] between = kingside ? new File[]{File.F, File.G} : new File[]{File.B, File.C, File.D};
        for (File f : between) if (board.pieceAt(new Square(f, rank)) != null) return false;
        return true;
    }
}