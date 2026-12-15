package software.ulpgc.chess.infrastructure.adapters.FEN;

import software.ulpgc.chess.architecture.domain.model.State;
import software.ulpgc.chess.architecture.ports.StateSerializer;

public class FenStateSerializer implements StateSerializer {

    @Override
    public String serialize(State state) {
        StringBuilder sb = new StringBuilder();

        StringBuilder castling = getCastlingStringBuilder(state);

        sb.append(castling.isEmpty() ? "-" : castling.toString()).append(" ");

        addEnPassantString(state, sb);

        addMovementsString(state, sb);

        return sb.toString().trim();
    }

    private static void addMovementsString(State state, StringBuilder sb) {
        sb.append(state.halfMoveClock()).append(" ").append(state.fullMoveNumber());
    }

    private static void addEnPassantString(State state, StringBuilder sb) {
        if (state.enPassantSquare() != null) {
            sb.append(state.enPassantSquare().notation()).append(" ");
        } else {
            sb.append("- ");
        }
    }

    private static StringBuilder getCastlingStringBuilder(State state) {
        StringBuilder castling = new StringBuilder();
        if (state.whiteCanCastleKingSide()) castling.append("K");
        if (state.whiteCanCastleQueenSide()) castling.append("Q");
        if (state.blackCanCastleKingSide()) castling.append("k");
        if (state.blackCanCastleQueenSide()) castling.append("q");
        return castling;
    }
}