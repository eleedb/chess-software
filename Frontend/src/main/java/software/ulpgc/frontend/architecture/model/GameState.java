package software.ulpgc.frontend.architecture.model;

import java.util.List;

/**
 * Game state exactly as the server sends it in each "state" message. These are null: {@code winner} if there is no
 * winner, {@code lastMove} if nobody has moved yet and {@code lastCapture} if the last move captured nothing.
 */
public record GameState(String whitePlayerId, String blackPlayerId, String fen, Side turn,
                        boolean started, boolean over, String status, Side winner, boolean inCheck,
                        double whiteTime, double blackTime, List<String> history,
                        List<PieceType> capturedByWhite, List<PieceType> capturedByBlack,
                        LastMove lastMove, Capture lastCapture) {
    public record LastMove(String from, String to) {
    }

    /** @param color the color of the captured piece */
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

    /** Material advantage: what one color has captured minus what the other has captured. */
    public int advantage(Side side) {
        return totalValue(capturedBy(side)) - totalValue(capturedBy(side.opposite()));
    }

    private static int totalValue(List<PieceType> pieces) {
        return pieces.stream().mapToInt(PieceType::value).sum();
    }
}
