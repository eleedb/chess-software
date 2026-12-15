package software.ulpgc.chess.architecture.domain.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Una partida de ajedrez: sus jugadas y las posiciones por las que ha pasado. Al recorrerla se obtienen las jugadas en orden.
 * Es inmutable: {@link #add} devuelve una partida nueva. No conoce las reglas: para mover se usa
 * {@link software.ulpgc.chess.architecture.domain.MoveAction}, y para saber cómo va la partida, {@link software.ulpgc.chess.architecture.domain.rules.GameReferee}.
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

    /** La partida que resulta de añadir esta jugada. No la valida: de eso se encarga MoveAction. */
    public Game add(Move move) {
        return new Game(append(moves, move), append(positions, position().after(move)));
    }

    @Override
    public Iterator<Move> iterator() {
        return moves.iterator();
    }

    /** Cuántas veces se ha dado la posición actual, contando esta. */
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
