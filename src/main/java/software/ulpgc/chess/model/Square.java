package software.ulpgc.chess.model;

public class Square {
    //tiene un rank y un file
    private final Rank rank;
    private final File file;

    public Square(File file, Rank rank) {
        this.rank = rank;
        this.file = file;
    }

    public int rank() { return rank.toInt(); }
    public int file() { return file.toInt(); }

    public static Square fromAlgebraic(String algebraic){
        if (algebraic == null || algebraic.length() != 2) {
            throw new IllegalArgumentException("Invalid format. Use algebraic notation: 'e2'");
        }
        int file = algebraic.toLowerCase().charAt(0) - 'a'; // 'a' -> 0, 'b' -> 1...
        int rank = Character.getNumericValue(algebraic.charAt(1)) - 1; // '1' -> 0, '2' -> 1...
        return new Square(new File(file), new Rank(rank));
    }

}
