package software.ulpgc.frontend.architecture.application;

import software.ulpgc.frontend.architecture.model.GameState;
import software.ulpgc.frontend.architecture.model.Position;
import software.ulpgc.frontend.architecture.model.Side;

/** The last state sent by the server and when it arrived, in milliseconds. */
record ReceivedState(GameState state, Position position, long receivedAt) {
    static ReceivedState now(GameState state) {
        return new ReceivedState(state, new Position(state.fen()), System.currentTimeMillis());
    }

    boolean isRunning() {
        return state.started() && !state.over();
    }

    /** Seconds a color has left, minus those elapsed since the state arrived. */
    int secondsLeft(Side side) {
        double seconds = state.time(side);
        if (isRunning() && state.turn() == side) seconds -= (System.currentTimeMillis() - receivedAt) / 1000.0;
        return (int) Math.ceil(Math.max(0, seconds));
    }
}
