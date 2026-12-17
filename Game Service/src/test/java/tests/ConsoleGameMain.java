package tests;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;

import java.util.Scanner;

/**
 * Manual testing tool: a two-player game in the console.
 * It used to live in architecture/model; it is test code, not domain code.
 * The automatic checks it had are now in {@link GameMoveTest} (and those of the room, in MatchService).
 */
public class ConsoleGameMain {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("==================================================");
        System.out.println("         STARTING VISUAL CONSOLE MODE             ");
        System.out.println("==================================================");

        Game game = new Game();
        System.out.println("Game started. Type 'exit' to finish.\n");

        while (new GameReferee(game).status() == GameStatus.ONGOING) {
            printBoard(game.board());
            System.out.println("\nTurn: " + (game.turn() == Color.WHITE ? "WHITE (♔)" : "BLACK (♚)"));

            System.out.print("Enter a move (e.g. 'e2 e4', or 'e7 e8 N' to promote to a knight): ");
            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("exit")) {
                System.out.println("Game ended by the user.");
                break;
            }

            String[] parts = input.split("\\s+");
            if (parts.length != 2 && parts.length != 3) {
                System.out.println("⚠️ Wrong format. Enter two squares separated by a space (e.g. 'e2 e4'),"
                        + " and the promotion piece if a pawn promotes (Q, R, B or N; queen by default).\n");
                continue;
            }
            try {
                Move move = new Move(Square.from(parts[0]), Square.from(parts[1]), promotionOf(parts));
                game = new MoveAction(game).execute(move);
                System.out.println("✅ Move made successfully!\n");
            } catch (IllegalArgumentException e) {
                System.out.println("⚠️ Square off the board or invalid format: " + e.getMessage() + "\n");
            } catch (InvalidMoveException e) {
                System.out.println("❌ INVALID MOVE: " + e.getMessage() + "\n");
            }
        }
        if (new GameReferee(game).status() != GameStatus.ONGOING) {
            printBoard(game.board());
            System.out.println("\nGame over: " + new GameReferee(game).status());
        }
        scanner.close();
    }

    /** The optional third word: the piece a pawn promotes to (null means a queen). */
    private static PieceType promotionOf(String[] parts) {
        if (parts.length < 3) return null;
        if (parts[2].length() != 1) throw new IllegalArgumentException("Invalid piece: " + parts[2]);
        return PieceType.fromSymbol(parts[2].charAt(0));
    }

    /** White at the bottom, as on a real board: rank 8 is printed first. */
    private static void printBoard(Board board) {
        System.out.println("\n     a    b    c    d    e    f    g    h ");
        System.out.println("  +----------------------------------------+");

        Rank[] ranks = Rank.values();
        for (int i = ranks.length - 1; i >= 0; i--) {
            Rank rank = ranks[i];
            System.out.print(rank.value() + " |");
            for (File file : File.values()) {
                Piece piece = board.pieceAt(new Square(file, rank));
                if (piece == null) {
                    System.out.print((rank.value() + file.value()) % 2 == 0 ? "  .  " : "     ");
                } else {
                    System.out.print(" " + piece.getSymbol() + " ");
                }
            }
            System.out.println("| " + rank.value());
        }

        System.out.println("  +----------------------------------------+");
        System.out.println("     a    b    c    d    e    f    g    h ");
    }
}
