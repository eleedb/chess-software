package software.ulpgc.chess.domain.model;

import java.util.Objects;

public class State {
    private final boolean whiteCanCastleKingSide;
    private final boolean whiteCanCastleQueenSide;
    private final boolean blackCanCastleKingSide;
    private final boolean blackCanCastleQueenSide;
    private final Square enPassantSquare;
    private final int halfMoveClock;
    private final int fullMoveNumber;

    public State(boolean whiteCanCastleKingSide, boolean whiteCanCastleQueenSide,
                 boolean blackCanCastleKingSide, boolean blackCanCastleQueenSide,
                 Square enPassantSquare, int halfMoveClock, int fullMoveNumber) {
        this.whiteCanCastleKingSide = whiteCanCastleKingSide;
        this.whiteCanCastleQueenSide = whiteCanCastleQueenSide;
        this.blackCanCastleKingSide = blackCanCastleKingSide;
        this.blackCanCastleQueenSide = blackCanCastleQueenSide;
        this.enPassantSquare = enPassantSquare;
        this.halfMoveClock = halfMoveClock;
        this.fullMoveNumber = fullMoveNumber;
    }

    public static State initial() {
        return new State(true, true, true, true, null, 0, 1);
    }

    public State nextStateAfterMove(Move move, Piece movedPiece) {
        boolean wKS = whiteCanCastleKingSide;
        boolean wQS = whiteCanCastleQueenSide;
        boolean bKS = blackCanCastleKingSide;
        boolean bQS = blackCanCastleQueenSide;

        if (movedPiece.type() == PieceType.KING) {
            if (movedPiece.color() == Color.WHITE) { wKS = false; wQS = false; }
            else { bKS = false; bQS = false; }
        }

        if (movedPiece.type() == PieceType.ROOK) {
            if (move.squareFrom().equals(new Square(File.H, Rank.R1))) wKS = false;
            if (move.squareFrom().equals(new Square(File.A, Rank.R1))) wQS = false;
            if (move.squareFrom().equals(new Square(File.H, Rank.R8))) bKS = false;
            if (move.squareFrom().equals(new Square(File.A, Rank.R8))) bQS = false;
        }

        return new State(wKS, wQS, bKS, bQS, null, 0, fullMoveNumber + 1);
    }

    public boolean isWhiteCanCastleKingSide() { return whiteCanCastleKingSide; }
    public boolean isWhiteCanCastleQueenSide() { return whiteCanCastleQueenSide; }
    public boolean isBlackCanCastleKingSide() { return blackCanCastleKingSide; }
    public boolean isBlackCanCastleQueenSide() { return blackCanCastleQueenSide; }
    public Square getEnPassantSquare() { return enPassantSquare; }
    public int getHalfMoveClock() { return halfMoveClock; }
    public int getFullMoveNumber() { return fullMoveNumber; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        State state = (State) o;
        return whiteCanCastleKingSide == state.whiteCanCastleKingSide &&
                whiteCanCastleQueenSide == state.whiteCanCastleQueenSide &&
                blackCanCastleKingSide == state.blackCanCastleKingSide &&
                blackCanCastleQueenSide == state.blackCanCastleQueenSide &&
                halfMoveClock == state.halfMoveClock &&
                fullMoveNumber == state.fullMoveNumber &&
                Objects.equals(enPassantSquare, state.enPassantSquare);
    }

    @Override
    public int hashCode() {
        return Objects.hash(whiteCanCastleKingSide, whiteCanCastleQueenSide,
                blackCanCastleKingSide, blackCanCastleQueenSide,
                enPassantSquare, halfMoveClock, fullMoveNumber);
    }

    @Override
    public String toString() {
        return "State{" +
                "W-Castle=" + (whiteCanCastleKingSide ? "K" : "") + (whiteCanCastleQueenSide ? "Q" : "") +
                ", B-Castle=" + (blackCanCastleKingSide ? "k" : "") + (blackCanCastleQueenSide ? "q" : "") +
                ", enPassant=" + enPassantSquare +
                ", halfMove=" + halfMoveClock +
                ", fullMove=" + fullMoveNumber +
                '}';
    }
}