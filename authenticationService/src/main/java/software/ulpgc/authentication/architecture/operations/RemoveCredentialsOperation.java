package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.TokenRepository;

/** Internal: RegisterService calls it when deleting an account. */
public class RemoveCredentialsOperation implements Operation {
    private final CredentialRepository credentials;
    private final TokenRepository sessions;
    private final TokenRepository resetTokens;

    public RemoveCredentialsOperation(CredentialRepository credentials, TokenRepository sessions, TokenRepository resetTokens) {
        this.credentials = credentials;
        this.sessions = sessions;
        this.resetTokens = resetTokens;
    }

    @Override
    public Output execute(Input input) {
        String userId = input.get("userId");
        sessions.removeAllOf(userId);
        resetTokens.removeAllOf(userId);
        credentials.remove(userId);
        return Response.noContent();
    }
}
