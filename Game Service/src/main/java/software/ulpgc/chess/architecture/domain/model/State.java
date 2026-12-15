package software.ulpgc.chess.architecture.domain.model;

public record State(boolean whiteCanCastleKingSide, boolean whiteCanCastleQueenSide, boolean blackCanCastleKingSide,
                    boolean blackCanCastleQueenSide, Square enPassantSquare, int halfMoveClock, int fullMoveNumber) {

    private static final Square A1 = Square.from("a1"), H1 = Square.from("h1"),
            A8 = Square.from("a8"), H8 = Square.from("h8");

    public static State initial() {
        return new State(true, true, true, true, null, 0, 1);
    }

    public State nextStateAfterMove(Move move, Piece movedPiece, Piece capturedPiece, Color currentTurn) {
        boolean wKS = whiteCanCastleKingSide, wQS = whiteCanCastleQueenSide;
        boolean bKS = blackCanCastleKingSide, bQS = blackCanCastleQueenSide;

        if (movedPiece.type() == PieceType.KING) {
            if (movedPiece.color() == Color.WHITE) {
                wKS = false; wQS = false;
            } else {
                bKS = false; bQS = false;
            }
        }

        for (Square s : new Square[]{move.from(), move.to()}) {
            if (s.equals(H1)) wKS = false;
            if (s.equals(A1)) wQS = false;
            if (s.equals(H8)) bKS = false;
            if (s.equals(A8)) bQS = false;
        }

        return new State(wKS, wQS, bKS, bQS,
                checkEnPassant(movedPiece, move),
                getNewHalfMoveClock(move, movedPiece, capturedPiece),
                checkNewFullNumber(currentTurn));
    }

    private int checkNewFullNumber(Color currentTurn) {
        if (currentTurn == Color.BLACK) {
            return fullMoveNumber + 1;
        }
        return fullMoveNumber;
    }

    private int getNewHalfMoveClock(Move move, Piece movedPiece, Piece capturedPiece) {
        boolean isPawnMove = movedPiece.type() == PieceType.PAWN;
        boolean isCapture = (capturedPiece != null) || (isPawnMove && move.to().equals(enPassantSquare));

        return (isPawnMove || isCapture) ? 0 : halfMoveClock + 1;
    }

    private Square checkEnPassant(Piece movedPiece, Move move) {
        if (movedPiece.type() == PieceType.PAWN) {
            int rankDiff = move.to().rank().value() - move.from().rank().value();
            if (Math.abs(rankDiff) == 2) {
                int middleRank = (move.from().rank().value() + move.to().rank().value()) / 2;
                return new Square(move.from().file(), Rank.from((char) ('0' + middleRank)));
            }
        }
        return null;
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