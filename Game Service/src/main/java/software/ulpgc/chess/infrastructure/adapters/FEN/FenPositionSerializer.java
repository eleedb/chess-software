package software.ulpgc.chess.infrastructure.adapters.FEN;

import software.ulpgc.chess.architecture.domain.model.Color;
import software.ulpgc.chess.architecture.domain.model.Position;
import software.ulpgc.chess.architecture.ports.BoardSerializer;
import software.ulpgc.chess.architecture.ports.PositionSerializer;
import software.ulpgc.chess.architecture.ports.StateSerializer;

/** Escribe el FEN completo: piezas, turno, enroques, captura al paso y contadores. */
public class FenPositionSerializer implements PositionSerializer {
    private final BoardSerializer boardSerializer;
    private final StateSerializer stateSerializer;

    public FenPositionSerializer(BoardSerializer boardSerializer, StateSerializer stateSerializer) {
        this.boardSerializer = boardSerializer;
        this.stateSerializer = stateSerializer;
    }

    @Override
    public String serialize(Position position) {
        return boardSerializer.serialize(position.board())
                + " " + (position.turn() == Color.WHITE ? "w" : "b")
                + " " + stateSerializer.serialize(position.state());
    }
}
