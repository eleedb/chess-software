package software.ulpgc.chess.architecture.domain.model;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;

import static software.ulpgc.chess.architecture.domain.model.File.*;
import static software.ulpgc.chess.architecture.domain.model.Rank.*;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("==================================================");
        System.out.println("       INICIANDO MODO VISUAL EN CONSOLA           ");
        System.out.println("==================================================");

        // 1. Inicializar la Sala y unirse los dos jugadores
        Room room = new Room("room-1", "A1B2", "Jugador1");
        room.joinPlayer("Jugador2");
        Game game = room.getGame();

        System.out.println("Partida iniciada. Escribe 'salir' para terminar.\n");

        // 2. Bucle principal de juego (Game Loop)
        while (true) {
            printBoard(game.getBoard());
            System.out.println("\nTurno de las: " + (game.getCurrentTurn() == Color.WHITE ? "BLANCAS (♔)" : "NEGRAS (♚)"));

            System.out.print("Introduce movimiento (ej. 'e2 e4'): ");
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
                // Parsear casillas origen y destino
                Square squareFrom = Square.from(parts[0]);
                Square squareTo = Square.from(parts[1]);

                // Crear y ejecutar el movimiento mediante la lógica del dominio
                Move move = new Move(squareFrom, squareTo, game.getCurrentTurn());
                game.makeMove(move);

                System.out.println("✅ Movimiento realizado con éxito!\n");

            } catch (IllegalArgumentException e) {
                System.out.println("⚠️ Posición fuera del tablero o formato no válido: " + e.getMessage() + "\n");
            } catch (InvalidMoveException e) {
                System.out.println("❌ MOVIMIENTO INVÁLIDO: " + e.getMessage() + "\n");
            } catch (Exception e) {
                System.out.println("❌ Error inesperado: " + e.getMessage() + "\n");
            }
        }
        scanner.close();
    }

    private static void printBoard(Board board) {
        System.out.println("\n     a    b    c    d    e    f    g    h ");
        System.out.println("  +----------------------------------------+");

        // Dibujamos de la fila 8 (índice 7) a la fila 1 (índice 0) para alineación visual estándar
        for (Rank rank : Rank.values()) {
            System.out.print(rank.value() + " |");
            for (File file : File.values()) {
                Square square = new Square(file, rank);
                Piece piece = board.pieceAt(square);

                if (piece == null) {
                    // Alternar casillas oscuras y claras visualmente
                    System.out.print((rank.value() + file.value()) % 2 == 0 ? "  .  " : "     ");
                } else {
                    System.out.print(" " + piece.getSymbol() + " ");
                }
            }
            System.out.println("| " + (rank.value()));
        }

        System.out.println("  +-------------------------------------+");
        System.out.println("     a    b    c    d    e    f    g    h ");
    }


    private static void realizar_pruebas(){
        System.out.println("==================================================");
        System.out.println("   INICIANDO PRUEBAS DEL DOMINIO DE AJEDREZ      ");
        System.out.println("==================================================\n");

        test1_CreacionYUnionASala();
        test2_MovimientoValidoDePeon();
        test3_MovimientoInvalidoLanzaExcepcion();

        System.out.println("==================================================");
        System.out.println("   ¡TODAS LAS PRUEBAS SE COMPLETARON CON ÉXITO!   ");
        System.out.println("==================================================");
    }

    private static void test1_CreacionYUnionASala() {
        System.out.println("[TEST 1] Creación de sala y unión de jugadores...");

        // 1. Crear sala por el Jugador 1
        Room room = new Room("room-123", "X7A2", "user-blancas");
        assert room.getStatus() == RoomStatus.WAITING : "La sala debe iniciar en estado WAITING";
        System.out.println("  ✔ Sala creada con código " + room.getCode() + " en estado WAITING");

        // 2. Unirse el Jugador 2
        room.joinPlayer("user-negras");
        assert room.getStatus() == RoomStatus.PLAYING : "La sala debe pasar a IN_PROGRESS";
        assert room.getGame() != null : "La partida debe haberse inicializado";

        System.out.println("  ✔ Jugador 'user-negras' unido. Estado de sala: " + room.getStatus());
        System.out.println("  ✔ PARTIDA INICIALIZADA CORRECTAMENTE.\n");
    }

    private static void test2_MovimientoValidoDePeon() {
        System.out.println("[TEST 2] Ejecución de un movimiento válido (Peón e2 -> e4)...");

        // Preparar sala y partida
        Room room = new Room("room-123", "X7A2", "user-blancas");
        room.joinPlayer("user-negras");
        Game game = room.getGame();

        // Posición e2 = (file: 4, rank: 1), e4 = (file: 4, rank: 3)
        Square e2 = new Square(E, R2);
        Square e4 = new Square(E, R4);
        Move movePeon = new Move(e2, e4, Color.WHITE);

        // Turno inicial debe ser BLANCAS
        assert game.getCurrentTurn() == Color.WHITE;

        // Hacer el movimiento
        game.makeMove(movePeon);

        // Verificar cambio físico en el tablero
        Board board = game.getBoard();
        assert board.pieceAt(e2) == null : "La casilla e2 debe quedar vacía";
        assert board.pieceAt(e4) != null : "La casilla e4 debe tener una pieza";
        assert board.pieceAt(e4).type() == PieceType.PAWN : "La pieza en e4 debe ser un Peón";

        // Verificar cambio de turno
        assert game.getCurrentTurn() == Color.BLACK : "El turno debió pasar a las NEGRAS";

        System.out.println("  ✔ Peón movido de e2 a e4 con éxito.");
        System.out.println("  ✔ Cambio de turno verificado: Ahora le toca a " + game.getCurrentTurn());
        System.out.println("  ✔ MOVIMIENTO VÁLIDO Y EJECUCIÓN FÍSICA CORRECTOS.\n");
    }

    private static void test3_MovimientoInvalidoLanzaExcepcion() {
        System.out.println("[TEST 3] Verificación de regla: Movimiento ilegal de la Reina atravesando piezas...");

        Room room = new Room("room-123", "X7A2", "user-blancas");
        room.joinPlayer("user-negras");
        Game game = room.getGame();

        // La Reina blanca está en d1 = (3,0). Intentar moverla a h5 = (7,4) al inicio de la partida.
        // Debe fallar porque la diagonal está bloqueada por el peón e2 = (4,1).
        Square d1 = new Square(D , R1);
        Square h5 = new Square(H, R5);
        Move moveReinaIlegal = new Move(d1, h5, Color.WHITE);

        try {
            game.makeMove(moveReinaIlegal);
            // Si llega a esta línea, la prueba ha fallado porque debió lanzar excepción
            System.err.println("  ❌ ERROR: El sistema permitió un movimiento de reina ilegal.");
            System.exit(1);
        } catch (InvalidMoveException e) {
            System.out.println("  ✔ Excepción capturada correctamente: \"" + e.getMessage() + "\"");
            System.out.println("  ✔ REGLAS DE MOVIMIENTO Y EXCEPCIONES DE DOMINIO CORRECTAS.\n");
        }
    }
}
