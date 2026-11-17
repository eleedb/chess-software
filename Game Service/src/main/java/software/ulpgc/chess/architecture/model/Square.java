package software.ulpgc.chess.architecture.model;

public record Square(File file, Rank rank) {
    public static Square from(String square){
        return new Square(File.from(square.toLowerCase().charAt(0)), Rank.from(square.toLowerCase().charAt(1)));
    }
    public static Square of(int i, int j) {
        i--;
        j--;
        return new Square(File.values()[i], Rank.values()[j]);
    }

    public Square towards(Square to) {
        if (this.equals(to)) return this;
        int fileStep = Integer.compare(to.file().value(), this.file().value());
        int rankStep = Integer.compare(to.rank().value(), this.rank().value());
        return Square.of(this.file().value() + fileStep, this.rank().value() + rankStep);

    }
}
