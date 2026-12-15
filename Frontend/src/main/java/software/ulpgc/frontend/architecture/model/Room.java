package software.ulpgc.frontend.architecture.model;

/** Sala de espera. {@code matchId} es null hasta que entra el rival. */
public record Room(String code, Status status, String matchId) {
    public enum Status { WAITING, PLAYING, FINISHED }
}
