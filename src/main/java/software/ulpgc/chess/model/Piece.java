package software.ulpgc.chess.model;

public record Piece(PieceType type, Color color) {
    public String getSymbol() {
        switch (type) {
            case KING   -> {
                if (color == Color.WHITE){
                    return "WKN";
                } return "BKN";
            }
            case QUEEN  -> {
                if (color == Color.WHITE){
                    return "WQN";
                } return "BQN";
            }
            case ROOK   -> {
                if (color == Color.WHITE){
                    return "WRK";
                } return "BRK";
            }
            case BISHOP -> {
                if (color == Color.WHITE){
                    return "WBS";
                } return "BBS";
            }
            case KNIGHT -> {
                if (color == Color.WHITE){
                    return "WKT";
                } return "BKT";
            }
            case PAWN   -> {
                if (color == Color.WHITE){
                    return "WPW";
                } return "BPW";
            }
        }
        return null;
    }
    //copy
}
