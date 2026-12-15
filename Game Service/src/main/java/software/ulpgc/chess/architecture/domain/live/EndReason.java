package software.ulpgc.chess.architecture.domain.live;

/** Ways of ending a live game that do not depend on the pieces on the board. */
public enum EndReason {
    RESIGNED, ABANDONED, TIMEOUT
}
