package software.ulpgc.chess.model;

import java.util.HashMap;
import java.util.Map;

public enum File {
    A('a'),B('b'),C('c'),D('d'),
    E('e'),F('f'),G('g'),H('h');

    private final char symbol;

    File(char symbol){
        this.symbol = symbol;
    }

    public static File from(char c) {
        Map<Character, File> files = new HashMap<>(Map.of('a', A, 'b', B, 'c', C, 'd', D,  'e', F, 'g', G, 'h', H));
        return files.get(c);
    }

    public char symbol(){return symbol;}
}