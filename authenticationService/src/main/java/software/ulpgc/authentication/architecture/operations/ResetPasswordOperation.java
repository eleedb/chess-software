package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.model.PasswordPolicy;
import software.ulpgc.authentication.architecture.model.Token;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordHasher;
import software.ulpgc.authentication.architecture.ports.TokenRepository;

import java.util.Optional;

/** Cambia la contraseña con el token recibido por email y cierra todas las sesiones abiertas. */
public class ResetPasswordOperation implements Operation {
    private final TokenRepository resetTokens;
    private final TokenRepository sessions;
    private final CredentialRepository credentials;
    private final PasswordHasher hasher;

    public ResetPasswordOperation(TokenRepository resetTokens, TokenRepository sessions,
                                  CredentialRepository credentials, PasswordHasher hasher) {
        this.resetTokens = resetTokens;
        this.sessions = sessions;
        this.credentials = credentials;
        this.hasher = hasher;
    }

    @Override
    public Output execute(Input input) {
        Optional<Token> token = resetTokens.find(input.get("token")).filter(t -> !t.isExpired());
        if (token.isEmpty()) return Response.error(400, "El enlace de recuperación no es válido o ha caducado");

        String password = input.get("password");
        if (!PasswordPolicy.isValid(password)) return Response.error(400, PasswordPolicy.REQUIREMENTS);

        String userId = token.get().userId();
        Credential credential = credentials.findByUserId(userId).orElseThrow();
        credentials.save(credential.withPasswordHash(hasher.hash(password)));
        resetTokens.removeAllOf(userId);
        sessions.removeAllOf(userId);
        return Response.noContent();
    }
}
