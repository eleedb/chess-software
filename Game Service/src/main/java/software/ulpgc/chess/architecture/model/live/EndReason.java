package software.ulpgc.chess.architecture.model.live;

/** Formas de terminar una partida en vivo que no dependen de las reglas del tablero. */
public enum EndReason {
    RESIGNED,
    ABANDONED,
    TIMEOUT
}
