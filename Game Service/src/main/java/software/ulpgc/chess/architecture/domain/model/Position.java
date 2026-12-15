package software.ulpgc.chess.architecture.domain.model;

/** A position of the game: the pieces, the state (castling, en passant and counters) and whose turn it is. */
public record Position(Board board, State state, Color turn) {

    public static Position initial() {
        return new Position(Board.initial(), State.initial(), Color.WHITE);
    }

    /** The position after the move. */
    public Position after(Move move) {
        Board nextBoard = board.move(move, state.enPassantSquare());
        State nextState = state.nextStateAfterMove(move, board.pieceAt(move.from()), board.pieceAt(move.to()), turn);
        return new Position(nextBoard, nextState, turn.opposite());
    }

    /** Two positions count as repeated if everything matches except the move counters. */
    public boolean isRepetitionOf(Position other) {
        return turn == other.turn && board.equals(other.board) && withoutCounters(state).equals(withoutCounters(other.state));
    }

    private static State withoutCounters(State state) {
        return new State(state.whiteCanCastleKingSide(), state.whiteCanCastleQueenSide(),
                state.blackCanCastleKingSide(), state.blackCanCastleQueenSide(), state.enPassantSquare(), 0, 0);
    }
}
