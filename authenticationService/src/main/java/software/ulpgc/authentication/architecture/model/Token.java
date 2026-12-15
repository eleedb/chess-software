package software.ulpgc.authentication.architecture.model;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/** Secret, temporary value linked to a user: used for sessions and for password recovery. */
public record Token(String value, String userId, Instant expiresAt) {
    private static final SecureRandom RANDOM = new SecureRandom();

    public static Token create(String userId, Duration validity) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String value = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return new Token(value, userId, Instant.now().plus(validity));
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }
}
