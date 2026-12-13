package software.ulpgc.chess.architecture.domain.live;

/** Formas de terminar una partida en vivo que no dependen de las piezas del tablero. */
public enum EndReason {
    RESIGNED, ABANDONED, TIMEOUT
}
