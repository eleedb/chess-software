package software.ulpgc.chess.domain.model;

public record Square(File file, Rank rank) {
    public static Square from(String square){
        return new Square(File.from(square.toLowerCase().charAt(0)), Rank.from(square.toLowerCase().charAt(1)));
    }

}
