package software.ulpgc.frontend.architecture.model;

/** Waiting room. {@code matchId} is null until the rival joins. */
public record Room(String code, Status status, String matchId) {
    public enum Status { WAITING, PLAYING, FINISHED }
}
