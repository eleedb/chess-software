package software.ulpgc.chess.architecture.domain.model;

import java.util.Arrays;
import java.util.List;

public record Square(File file, Rank rank) {
    public static final List<Square> ALL = Arrays.stream(Rank.values())
            .flatMap(rank -> Arrays.stream(File.values()).map(file -> new Square(file, rank)))
            .toList();

    public static Square from(String square){
        if (square == null || square.length() != 2)
            throw new IllegalArgumentException("Casilla no válida: " + square);
        File file = File.from(Character.toLowerCase(square.charAt(0)));
        Rank rank = Rank.from(square.charAt(1));
        if (file == null || rank == null) throw new IllegalArgumentException("Casilla no válida: " + square);
        return new Square(file, rank);
    }
    public static Square of(int i, int j) {
        return new Square(File.values()[i-1], Rank.values()[j-1]);
    }

    public Square towards(Square to) {
        if (this.equals(to)) return this;
        int fileStep = Integer.compare(to.file().value(), this.file().value());
        int rankStep = Integer.compare(to.rank().value(), this.rank().value());
        return Square.of(this.file().value() + fileStep, this.rank().value() + rankStep);

    }
    public String notation() {
        return "" + file.symbol() + rank.symbol();
    }
}
