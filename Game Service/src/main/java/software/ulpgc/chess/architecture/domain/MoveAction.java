package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.model.Game;
import software.ulpgc.chess.architecture.domain.model.GameStatus;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;
import software.ulpgc.chess.architecture.domain.rules.MoveValidator;

/**
 * Makes a move: asks {@link MoveValidator} whether it is legal and, if so, records it in the game.
 * Every move must go through here, because {@link Game#add} does not validate.
 */
public class MoveAction {
    private final Game game;

    public MoveAction(Game game) {
        this.game = game;
    }

    /** Returns the game with the move made; the original does not change. */
    public Game execute(Move move) {
        if (new GameReferee(game).status() != GameStatus.ONGOING) throw new InvalidMoveException("The game is over.");
        if (!new MoveValidator(game.position()).isLegal(move)) throw new InvalidMoveException("Illegal move.");
        return game.add(move);
    }
}
