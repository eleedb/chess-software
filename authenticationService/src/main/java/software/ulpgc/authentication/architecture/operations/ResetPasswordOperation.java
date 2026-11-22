package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.domain.exception.WeakPasswordException;
import software.ulpgc.authentication.architecture.domain.service.PasswordPolicy;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.model.PasswordResetToken;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordHasher;
import software.ulpgc.authentication.architecture.ports.PasswordResetTokenRepository;
import software.ulpgc.authentication.architecture.ports.SessionRepository;

import java.time.Clock;
import java.util.Optional;

/** Cambia la contraseña usando el token recibido por email y cierra todas las sesiones abiertas. */
public class ResetPasswordOperation implements Operation {
    private static final String INVALID_TOKEN = "El enlace de recuperación no es válido o ha caducado";

    private final PasswordResetTokenRepository resetTokens;
    private final CredentialRepository credentials;
    private final SessionRepository sessions;
    private final PasswordHasher hasher;
    private final PasswordPolicy policy;
    private final Clock clock;

    public ResetPasswordOperation(PasswordResetTokenRepository resetTokens, CredentialRepository credentials,
                                  SessionRepository sessions, PasswordHasher hasher,
                                  PasswordPolicy policy, Clock clock) {
        this.resetTokens = resetTokens;
        this.credentials = credentials;
        this.sessions = sessions;
        this.hasher = hasher;
        this.policy = policy;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        String tokenValue = input.get("token"), password = input.get("password");
        if (tokenValue == null || password == null) return Response.error(400, "Faltan token o password");

        Optional<PasswordResetToken> token = resetTokens.find(tokenValue);
        if (token.isEmpty() || token.get().isExpiredAt(clock.instant())) {
            token.ifPresent(t -> resetTokens.remove(t.token()));
            return Response.error(400, INVALID_TOKEN);
        }
        try {
            policy.check(password);
        } catch (WeakPasswordException e) {
            return Response.error(400, e.getMessage());
        }
        Optional<Credential> credential = credentials.findByUserId(token.get().userId());
        if (credential.isEmpty()) {
            resetTokens.remove(tokenValue);
            return Response.error(400, INVALID_TOKEN);
        }
        credentials.update(credential.get().withPasswordHash(hasher.hash(password)));
        resetTokens.removeAllOf(credential.get().userId());
        sessions.removeAllOf(credential.get().userId());
        return Response.noContent();
    }
}
