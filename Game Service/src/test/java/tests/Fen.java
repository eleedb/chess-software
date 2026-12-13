package tests;

import software.ulpgc.chess.architecture.domain.game.Game;
import software.ulpgc.chess.architecture.domain.model.*;

import java.util.HashMap;
import java.util.Map;

/** Crea una partida a partir de una posición FEN ("piezas turno enroques al-paso"), para preparar los tests. */
final class Fen {
    private Fen() {}

    static Game parse(String fen) {
        String[] parts = fen.split(" ");
        String[] ranks = parts[0].split("/");
        Map<Square, Piece> pieces = new HashMap<>();
        for (int i = 0; i < 8; i++) {
            int file = 1;
            for (char c : ranks[i].toCharArray()) {
                if (Character.isDigit(c)) file += c - '0';
                else pieces.put(new Square(file++, 8 - i),
                        new Piece(Character.isUpperCase(c) ? Color.WHITE : Color.BLACK, PieceType.fromSymbol(c)));
            }
        }
        String castling = parts[2];
        State state = new State(parts[1].equals("w") ? Color.WHITE : Color.BLACK,
                castling.contains("K"), castling.contains("Q"), castling.contains("k"), castling.contains("q"),
                parts[3].equals("-") ? null : Square.from(parts[3]));
        return new Game(new Board(pieces), state);
    }
}
