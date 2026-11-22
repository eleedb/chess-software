package software.ulpgc.authentication.architecture.model;

import java.time.Instant;

/** Token de un solo uso enviado por correo para restablecer la contraseña. */
public record PasswordResetToken(String token, String userId, Instant expiresAt) {
    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
