package software.ulpgc.chess.model;

import java.util.HashMap;
import java.util.Map;

public enum File {
    A('a'),B('b'),C('c'),D('d'),
    E('e'),F('f'),G('g'),H('h');

    private final char symbol;
    private static final Map<Character, File> mappings = new HashMap<>(Map.of(
            'a', A, 'b', B, 'c', C, 'd', D,
            'e', E, 'f', F, 'g', G, 'h', H));

    File(char symbol){
        this.symbol = symbol;
    }

    public static File from(char c) {
        return mappings.get(c);
    }

    public char symbol(){return symbol;}
}