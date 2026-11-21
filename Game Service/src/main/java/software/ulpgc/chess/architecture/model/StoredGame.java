package software.ulpgc.chess.architecture.model;

import java.util.ArrayList;
import java.util.List;

public record StoredGame(String id, List<String> moves) {
    public StoredGame { moves = List.copyOf(moves); }

    public StoredGame withMove(String uci) {
        List<String> updated = new ArrayList<>(moves);
        updated.add(uci);
        return new StoredGame(id, updated);
    }

    public Game replay() {
        Game game = new Game(Board.initial(), State.initial());
        for (String uci : moves) game.makeMove(Move.fromUci(uci, game.getCurrentTurn()));
        return game;
    }
}