package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.model.PasswordResetToken;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordResetNotifier;
import software.ulpgc.authentication.architecture.ports.PasswordResetTokenRepository;
import software.ulpgc.authentication.architecture.ports.TokenGenerator;

import java.time.Clock;
import java.time.Duration;

/**
 * "He olvidado mi contraseña": genera un token de un solo uso y se lo envía al email de la cuenta.
 * Responde siempre 202 para no revelar qué emails están registrados.
 */
public class RequestPasswordResetOperation implements Operation {
    private final CredentialRepository credentials;
    private final PasswordResetTokenRepository resetTokens;
    private final TokenGenerator tokens;
    private final PasswordResetNotifier notifier;
    private final Clock clock;
    private final Duration tokenDuration;

    public RequestPasswordResetOperation(CredentialRepository credentials, PasswordResetTokenRepository resetTokens,
                                         TokenGenerator tokens, PasswordResetNotifier notifier,
                                         Clock clock, Duration tokenDuration) {
        this.credentials = credentials;
        this.resetTokens = resetTokens;
        this.tokens = tokens;
        this.notifier = notifier;
        this.clock = clock;
        this.tokenDuration = tokenDuration;
    }

    @Override
    public Output execute(Input input) {
        String email = input.get("email");
        if (email == null || email.isBlank()) return Response.error(400, "Falta email");

        credentials.findByLogin(email)
                .filter(c -> c.email().equalsIgnoreCase(email))
                .ifPresent(c -> {
                    resetTokens.removeAllOf(c.userId()); // solo vale el último token pedido
                    PasswordResetToken token = new PasswordResetToken(
                            tokens.generate(), c.userId(), clock.instant().plus(tokenDuration));
                    resetTokens.save(token);
                    notifier.sendResetToken(c.email(), token.token());
                });
        return Response.accepted();
    }
}
