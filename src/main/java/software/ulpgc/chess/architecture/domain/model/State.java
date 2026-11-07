package software.ulpgc.chess.architecture.domain.model;

public record State(boolean whiteCanCastleKingSide, boolean whiteCanCastleQueenSide, boolean blackCanCastleKingSide,
                    boolean blackCanCastleQueenSide, Square enPassantSquare, int halfMoveClock, int fullMoveNumber) {

    public static State initial() {
        return new State(true, true, true, true, null, 0, 1);
    }

    public State nextStateAfterMove(Move move, Piece movedPiece, Piece capturedPiece, Color currentTurn) {
        boolean wKS = whiteCanCastleKingSide;
        boolean wQS = whiteCanCastleQueenSide;
        boolean bKS = blackCanCastleKingSide;
        boolean bQS = blackCanCastleQueenSide;

        if (movedPiece.type() == PieceType.KING) {
            if (movedPiece.color() == Color.WHITE) {
                wKS = false;
                wQS = false;
            } else {
                bKS = false;
                bQS = false;
            }
        }

        if (movedPiece.type() == PieceType.ROOK) {
            if (move.squareFrom().equals(new Square(File.H, Rank.R1))) wKS = false;
            if (move.squareFrom().equals(new Square(File.A, Rank.R1))) wQS = false;
            if (move.squareFrom().equals(new Square(File.H, Rank.R8))) bKS = false;
            if (move.squareFrom().equals(new Square(File.A, Rank.R8))) bQS = false;
        }
        
        Square newEnpassant = checkEnPassant(movedPiece, move);

        int newHalfMoveClock = getNewHalfMoveClock(move, movedPiece, capturedPiece);

        int newFullMoveNumber = checkNewFullNumber(currentTurn);

        return new State(wKS, wQS, bKS, bQS, newEnpassant, newHalfMoveClock, fullMoveNumber);
    }

    private int checkNewFullNumber(Color currentTurn) {
        if (currentTurn == Color.BLACK) {
            return fullMoveNumber + 1;
        }
        return fullMoveNumber;
    }

    private int getNewHalfMoveClock(Move move, Piece movedPiece, Piece capturedPiece) {
        boolean isPawnMove = movedPiece.type() == PieceType.PAWN;
        boolean isCapture = (capturedPiece != null) || (isPawnMove && move.squareTo().equals(enPassantSquare));

        return (isPawnMove || isCapture) ? 0 : halfMoveClock + 1;
    }

    private Square checkEnPassant(Piece movedPiece, Move move) {
        if (movedPiece.type() == PieceType.PAWN) {
            int rankDiff = move.squareTo().rank().value() - move.squareFrom().rank().value();
            if (Math.abs(rankDiff) == 2) {
                int middleRank = (move.squareFrom().rank().value() + move.squareTo().rank().value()) / 2;
                return new Square(move.squareFrom().file(), Rank.from((char) ('0' + middleRank)));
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