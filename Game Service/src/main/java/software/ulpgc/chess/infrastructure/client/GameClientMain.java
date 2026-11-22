package software.ulpgc.chess.infrastructure.client;

import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.infrastructure.adapters.JsonGameCodec;

import java.util.Scanner;

public class GameClientMain {
    public static void main(String[] args) throws Exception {
        String url = System.getenv().getOrDefault("GAME_URL", "http://localhost");
        GameServiceClient client = new GameServiceClient(url);
        JsonGameCodec codec = new JsonGameCodec();

        System.out.println("Cliente de GameService -> " + url + "/api/games");
        System.out.println("Comandos: new | get | move <origen> <destino> [promoción] | quit");

        String id = null;
        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.print("> ");
            if (!in.hasNextLine()) break;
            String[] p = in.nextLine().trim().split("\\s+");
            try {
                switch (p[0].toLowerCase()) {
                    case "new" -> {
                        id = client.create();
                        System.out.println("Partida creada: " + id);
                    }
                    case "get" -> {
                        if (id == null) { System.out.println("Primero usa 'new'."); break; }
                        show(client.retrieve(id), codec);
                    }
                    case "move" -> {
                        if (id == null) { System.out.println("Primero usa 'new'."); break; }
                        if (p.length < 3) { System.out.println("Uso: move e2 e4 [q]"); break; }
                        show(client.move(id, p[1], p[2], p.length > 3 ? p[3] : null), codec);
                    }
                    case "quit" -> { return; }
                    default -> System.out.println("Comando desconocido.");
                }
            } catch (java.io.IOException e) {
                System.out.println("Error de red: " + e.getMessage());
            }
        }
    }

    private static void show(GameServiceClient.Reply reply, JsonGameCodec codec) {
        if (!reply.ok()) {
            System.out.println("HTTP " + reply.status() + ": " + reply.body());
            return;
        }
        var stored = codec.decode(reply.body());
        Game game = stored.replay();
        System.out.println("Jugadas: " + stored.moves());
        System.out.println("Turno: " + game.getCurrentTurn() + " | Estado: " + game.getStatus()
                + (game.isInCheck() ? " | JAQUE" : ""));
    }
}