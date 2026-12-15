package software.ulpgc.frontend.architecture.model;

import java.util.List;

/**
 * Estado de la partida tal y como lo envía el servidor en cada mensaje "state". Son null: {@code winner} si no hay
 * ganador, {@code lastMove} si aún no se ha movido y {@code lastCapture} si la última jugada no ha capturado nada.
 */
public record GameState(String whitePlayerId, String blackPlayerId, String fen, Side turn,
                        boolean started, boolean over, String status, Side winner, boolean inCheck,
                        double whiteTime, double blackTime, List<String> history,
                        List<PieceType> capturedByWhite, List<PieceType> capturedByBlack,
                        LastMove lastMove, Capture lastCapture) {
    public record LastMove(String from, String to) {
    }

    /** @param color el color de la pieza capturada */
    public record Capture(String square, PieceType piece, Side color) {
    }

    public String playerId(Side side) {
        return side == Side.WHITE ? whitePlayerId : blackPlayerId;
    }

    public double time(Side side) {
        return side == Side.WHITE ? whiteTime : blackTime;
    }

    public List<PieceType> capturedBy(Side side) {
        return side == Side.WHITE ? capturedByWhite : capturedByBlack;
    }

    /** Ventaja de material: lo que ha capturado un color menos lo que ha capturado el otro. */
    public int advantage(Side side) {
        return totalValue(capturedBy(side)) - totalValue(capturedBy(side.opposite()));
    }

    private static int totalValue(List<PieceType> pieces) {
        return pieces.stream().mapToInt(PieceType::value).sum();
    }
}
