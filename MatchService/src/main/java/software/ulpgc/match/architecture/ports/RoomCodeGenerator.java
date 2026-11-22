package software.ulpgc.match.architecture.ports;

public interface RoomCodeGenerator {
    /** Código corto y fácil de dictar para compartir la sala. */
    String next();
}
