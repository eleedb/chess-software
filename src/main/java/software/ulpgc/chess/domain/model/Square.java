package software.ulpgc.chess.domain.model;

import java.util.Arrays;

public record Square(File file, Rank rank) {
    public static Square from(String square){
        return new Square(File.from(square.toLowerCase().charAt(0)), Rank.from(square.toLowerCase().charAt(1)));
    }
    public static Square of(int i, int j) {
        i--;
        j--;
        return new Square(File.values()[i], Rank.values()[j]);
    }
}
