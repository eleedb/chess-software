package tests;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.MoveAction;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;

import java.util.Scanner;

/**
 * Herramienta manual de prueba: partida a dos jugadores en la consola.
 * Antes vivía en architecture/model; es código de prueba, no del dominio.
 * Las comprobaciones automáticas que tenía están ahora en {@link GameMoveTest} (y las de la sala en MatchService).
 */
public class ConsoleGameMain {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("==================================================");
        System.out.println("       INICIANDO MODO VISUAL EN CONSOLA           ");
        System.out.println("==================================================");

        Game game = new Game();
        System.out.println("Partida iniciada. Escribe 'salir' para terminar.\n");

        while (new GameReferee(game).status() == GameStatus.ONGOING) {
            printBoard(game.board());
            System.out.println("\nTurno de las: " + (game.turn() == Color.WHITE ? "BLANCAS (♔)" : "NEGRAS (♚)"));

            System.out.print("Introduce movimiento (ej. 'e2 e4'): ");
            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("salir")) {
                System.out.println("Partida finalizada por el usuario.");
                break;
            }

            String[] parts = input.split("\\s+");
            if (parts.length != 2) {
                System.out.println("⚠️ Formato incorrecto. Debes introducir dos posiciones separadas por espacio (ej. 'e2 e4').\n");
                continue;
            }
            try {
                Move move = new Move(Square.from(parts[0]), Square.from(parts[1]), null);
                game = new MoveAction(game).execute(move);
                System.out.println("✅ Movimiento realizado con éxito!\n");
            } catch (IllegalArgumentException e) {
                System.out.println("⚠️ Posición fuera del tablero o formato no válido: " + e.getMessage() + "\n");
            } catch (InvalidMoveException e) {
                System.out.println("❌ MOVIMIENTO INVÁLIDO: " + e.getMessage() + "\n");
            }
        }
        if (new GameReferee(game).status() != GameStatus.ONGOING) {
            printBoard(game.board());
            System.out.println("\nPartida terminada: " + new GameReferee(game).status());
        }
        scanner.close();
    }

    private static void printBoard(Board board) {
        System.out.println("\n     a    b    c    d    e    f    g    h ");
        System.out.println("  +----------------------------------------+");

        for (Rank rank : Rank.values()) {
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
