package software.ulpgc.chess.architecture.domain.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A chess game: its moves and the positions it has gone through. Iterating over it gives the moves in order.
 * It is immutable: {@link #add} returns a new game. It does not know the rules: to move, use
 * {@link software.ulpgc.chess.architecture.domain.MoveAction}, and to know how the game stands, {@link software.ulpgc.chess.architecture.domain.rules.GameReferee}.
 */
public final class Game implements Iterable<Move> {
    private final List<Move> moves;
    private final List<Position> positions;

    public Game() {
        this(Position.initial());
    }

    public Game(Position startingPosition) {
        this(List.of(), List.of(startingPosition));
    }

    private Game(List<Move> moves, List<Position> positions) {
        this.moves = moves;
        this.positions = positions;
    }

    /** The game that results from adding this move. It does not validate it: MoveAction takes care of that. */
    public Game add(Move move) {
        return new Game(append(moves, move), append(positions, position().after(move)));
    }

    @Override
    public Iterator<Move> iterator() {
        return moves.iterator();
    }

    /** How many times the current position has occurred, including this one. */
    public long timesCurrentPositionSeen() {
        return positions.stream().filter(position()::isRepetitionOf).count();
    }

    public Position startingPosition() { return positions.getFirst(); }
    public Position position() { return positions.getLast(); }
    public Board board() { return position().board(); }
    public Color turn() { return position().turn(); }

    private static <T> List<T> append(List<T> list, T item) {
        List<T> result = new ArrayList<>(list);
        result.add(item);
        return List.copyOf(result);
    }
}
