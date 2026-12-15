package software.ulpgc.chess.infrastructure.client;

import software.ulpgc.chess.architecture.domain.model.Game;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;
import software.ulpgc.chess.architecture.domain.live.StoredGame;

import com.google.gson.Gson;

import java.util.Scanner;

public class GameClientMain {
    public static void main(String[] args) throws Exception {
        String url = System.getenv().getOrDefault("GAME_URL", "http://localhost");
        GameServiceClient client = new GameServiceClient(url);
        Gson gson = new Gson();

        System.out.println("GameService client -> " + url + "/api/games");
        System.out.println("Commands: new | get | move <from> <to> [promotion] | quit");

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
                        System.out.println("Game created: " + id);
                    }
                    case "get" -> {
                        if (id == null) { System.out.println("Use 'new' first."); break; }
                        show(client.retrieve(id), gson);
                    }
                    case "move" -> {
                        if (id == null) { System.out.println("Use 'new' first."); break; }
                        if (p.length < 3) { System.out.println("Usage: move e2 e4 [q]"); break; }
                        show(client.move(id, p[1], p[2], p.length > 3 ? p[3] : null), gson);
                    }
                    case "quit" -> { return; }
                    default -> System.out.println("Unknown command.");
                }
            } catch (java.io.IOException e) {
                System.out.println("Network error: " + e.getMessage());
            }
        }
    }

    private static void show(GameServiceClient.Reply reply, Gson gson) {
        if (!reply.ok()) {
            System.out.println("HTTP " + reply.status() + ": " + reply.body());
            return;
        }
        var stored = gson.fromJson(reply.body(), StoredGame.class);
        Game game = stored.replay();
        GameReferee referee = new GameReferee(game);
        System.out.println("Moves: " + stored.moves());
        System.out.println("Turn: " + game.turn() + " | Status: " + referee.status()
                + (referee.isInCheck() ? " | CHECK" : ""));
    }
}