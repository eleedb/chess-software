package software.ulpgc.chess.architecture.domain.model;

/** Una posición de la partida: las piezas, el estado (enroques, captura al paso y contadores) y a quién le toca. */
public record Position(Board board, State state, Color turn) {

    public static Position initial() {
        return new Position(Board.initial(), State.initial(), Color.WHITE);
    }

    /** La posición que queda tras la jugada. */
    public Position after(Move move) {
        Board nextBoard = board.move(move, state.enPassantSquare());
        State nextState = state.nextStateAfterMove(move, board.pieceAt(move.from()), board.pieceAt(move.to()), turn);
        return new Position(nextBoard, nextState, turn.opposite());
    }

    /** Dos posiciones cuentan como repetidas si coincide todo menos los contadores de jugadas. */
    public boolean isRepetitionOf(Position other) {
        return turn == other.turn && board.equals(other.board) && withoutCounters(state).equals(withoutCounters(other.state));
    }

    private static State withoutCounters(State state) {
        return new State(state.whiteCanCastleKingSide(), state.whiteCanCastleQueenSide(),
                state.blackCanCastleKingSide(), state.blackCanCastleQueenSide(), state.enPassantSquare(), 0, 0);
    }
}
