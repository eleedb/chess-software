package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.model.Token;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordResetNotifier;
import software.ulpgc.authentication.architecture.ports.TokenRepository;

import java.time.Duration;

/** "I forgot my password". Always answers 202 so as not to reveal which emails are registered. */
public class RequestPasswordResetOperation implements Operation {
    private static final Duration TOKEN_DURATION = Duration.ofMinutes(30);

    private final CredentialRepository credentials;
    private final TokenRepository resetTokens;
    private final PasswordResetNotifier notifier;

    public RequestPasswordResetOperation(CredentialRepository credentials, TokenRepository resetTokens,
                                         PasswordResetNotifier notifier) {
        this.credentials = credentials;
        this.resetTokens = resetTokens;
        this.notifier = notifier;
    }

    @Override
    public Output execute(Input input) {
        credentials.findByEmail(input.get("email")).ifPresent(credential -> {
            Token token = resetToken(credential);
            notifier.sendResetToken(credential.email(), token.value());
        });
        return Response.accepted();
    }

    private Token resetToken(Credential credential) {
        resetTokens.removeAllOf(credential.userId());
        Token token = Token.create(credential.userId(), TOKEN_DURATION);
        resetTokens.save(token);
        return token;
    }
}
