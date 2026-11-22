package software.ulpgc.authentication.architecture.model;

import java.time.Instant;

/** Sesión abierta tras un login correcto. */
public record Session(String token, String userId, Instant expiresAt) {
    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
