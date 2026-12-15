package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.model.Game;
import software.ulpgc.chess.architecture.domain.model.GameStatus;
import software.ulpgc.chess.architecture.domain.model.Square;

import java.util.List;

import static software.ulpgc.chess.architecture.domain.model.GameStatus.*;

/** El árbitro de una partida: dice si sigue o ha terminado (mate, ahogado o tablas), si hay jaque y qué jugadas son legales. */
public class GameReferee {
    private final Game game;
    private final MoveValidator validator;
    private final GameStatus status;

    public GameReferee(Game game) {
        this.game = game;
        this.validator = new MoveValidator(game.position());
        this.status = computeStatus();
    }

    public GameStatus status() {
        return status;
    }

    /** Si está en jaque el bando al que le toca mover. */
    public boolean isInCheck() {
        return validator.isInCheck();
    }

    public List<Square> legalTargets(Square from) {
        return validator.legalTargets(from);
    }

    private GameStatus computeStatus() {
        if (!validator.hasLegalMoves()) return isInCheck() ? CHECKMATE : STALEMATE;
        if (game.board().hasInsufficientMaterial()) return INSUFFICIENT_MATERIAL;
        if (game.position().state().halfMoveClock() >= 100) return FIFTY_MOVE_RULE; // 50 jugadas de cada bando
        if (game.timesCurrentPositionSeen() >= 3) return THREEFOLD_REPETITION;
        return ONGOING;
    }
}
