package software.ulpgc.chess.domain.model;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public enum File {
    A('a'),B('b'),C('c'),D('d'),
    E('e'),F('f'),G('g'),H('h');

    private final char symbol;
    private static final Map<Character, File> mappings = new HashMap<>(Map.of(
            'a', A, 'b', B, 'c', C, 'd', D,
            'e', E, 'f', F, 'g', G, 'h', H));
    private static final Map<File, Integer> fileValues = new HashMap<>(Map.of(
            A, 1, B, 2, C, 3, D, 4,
            E, 5, F, 6, G, 7, H, 8));

    File(char symbol){
        this.symbol = symbol;
    }

    public static File from(char c) {
        return Arrays.stream(File.values())
                .filter(file -> file.symbol() == c)
                .findFirst()
                .orElse(null);
    }

    public int value(){
        return fileValues.get(this);
    }

    public char symbol(){return symbol;}
}
