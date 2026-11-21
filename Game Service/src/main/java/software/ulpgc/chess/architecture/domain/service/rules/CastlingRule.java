package software.ulpgc.chess.architecture.domain.service.rules;

import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.Rule;
import software.ulpgc.chess.architecture.model.*;

public class CastlingRule implements Rule {
    private final MoveValidator engine;
    private final Board board;
    private final State state;

    public CastlingRule(MoveValidator rulesEngine) {
        this.engine = rulesEngine;
        this.board = rulesEngine.getBoard();
        this.state = rulesEngine.getState();
    }

    @Override
    public boolean checkRule(Move move) {
        Piece piece = board.pieceAt(move.squareFrom());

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

    private boolean isCastlingAttempt(Move move) {
        int fileDiff = Math.abs(move.squareTo().file().value() - move.squareFrom().file().value());
        return fileDiff == 2 && move.squareFrom().rank() == move.squareTo().rank();
    }

    private boolean hasCastlingRight(Color color, boolean isKingside) {
        return color == Color.WHITE
                ? (isKingside ? state.whiteCanCastleKingSide() : state.whiteCanCastleQueenSide())
                : (isKingside ? state.blackCanCastleKingSide() : state.blackCanCastleQueenSide());
    }

    private boolean isPathClear(Rank rank, boolean isKingside) {
        File[] between = isKingside ? new File[]{File.F, File.G} : new File[]{File.B, File.C, File.D};
        for (File f : between) if (board.pieceAt(new Square(f, rank)) != null) return false;
        return true;
    }
}