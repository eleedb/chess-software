package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.model.Game;
import software.ulpgc.chess.architecture.domain.model.GameStatus;
import software.ulpgc.chess.architecture.domain.model.Move;
import software.ulpgc.chess.architecture.domain.rules.GameReferee;
import software.ulpgc.chess.architecture.domain.rules.MoveValidator;

/**
 * Realiza una jugada: pregunta a {@link MoveValidator} si es legal y, si lo es, la registra en la partida.
 * Para mover hay que pasar siempre por aquí, porque {@link Game#add} no valida.
 */
public class MoveAction {
    private final Game game;

    public MoveAction(Game game) {
        this.game = game;
    }

    /** Devuelve la partida con la jugada hecha; la original no cambia. */
    public Game execute(Move move) {
        if (new GameReferee(game).status() != GameStatus.ONGOING) throw new InvalidMoveException("La partida ha terminado.");
        if (!new MoveValidator(game.position()).isLegal(move)) throw new InvalidMoveException("El movimiento no es válido.");
        return game.add(move);
    }
}
