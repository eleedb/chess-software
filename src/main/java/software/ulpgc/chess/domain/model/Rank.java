package software.ulpgc.chess.domain.model;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public enum Rank {
    R1(1), R2(2), R3(3), R4(4),
    R5(5), R6(6), R7(7), R8(8)
    ;
    private final int value;
    private static final Map<Character, Rank> mappings = new HashMap<>(Map.of(
            '1', R1, '2', R2, '3', R3, '4', R4,
            '5', R5, '6', R6, '7', R7, '8', R8));
    Rank(int value) {
        this.value = value;
    }

    public static Rank from(char c) {
        return Arrays.stream(Rank.values())
                .filter(rank -> rank.symbol() == c)
                .findFirst()
                .orElse(null);
    }

    public int value() {return value;}
    public char symbol(){return (char)value;}
}