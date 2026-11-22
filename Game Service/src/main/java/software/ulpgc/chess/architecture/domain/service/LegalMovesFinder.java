package software.ulpgc.chess.architecture.domain.service;

import software.ulpgc.chess.architecture.model.*;

import java.util.ArrayList;
import java.util.List;

/** Casillas a las que puede moverse legalmente la pieza de una casilla, en el turno actual. */
public class LegalMovesFinder {

    public List<Square> targetsFrom(Game game, Square from) {
        Color turn = game.getCurrentTurn();
        MoveValidator validator = new MoveValidator(turn, game.getBoard(), game.getState());
        List<Square> targets = new ArrayList<>();
        for (Rank rank : Rank.values())
            for (File file : File.values()) {
                Square to = new Square(file, rank);
                if (validator.isValidMove(new Move(from, to, turn))) targets.add(to);
            }
        return targets;
    }
}
