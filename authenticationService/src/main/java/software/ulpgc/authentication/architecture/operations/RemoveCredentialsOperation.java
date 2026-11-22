package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordResetTokenRepository;
import software.ulpgc.authentication.architecture.ports.SessionRepository;

/** Uso interno (lo llama RegisterService al dar de baja): borra credenciales, sesiones y tokens. */
public class RemoveCredentialsOperation implements Operation {
    private final CredentialRepository credentials;
    private final SessionRepository sessions;
    private final PasswordResetTokenRepository resetTokens;

    public RemoveCredentialsOperation(CredentialRepository credentials, SessionRepository sessions,
                                      PasswordResetTokenRepository resetTokens) {
        this.credentials = credentials;
        this.sessions = sessions;
        this.resetTokens = resetTokens;
    }

    @Override
    public Output execute(Input input) {
        String userId = input.get("userId");
        if (userId == null || userId.isBlank()) return Response.error(400, "Falta userId");
        sessions.removeAllOf(userId);
        resetTokens.removeAllOf(userId);
        return credentials.remove(userId) ? Response.noContent() : Response.error(404, "Credenciales no encontradas");
    }
}
