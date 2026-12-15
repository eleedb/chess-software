package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.model.PasswordPolicy;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordHasher;

import java.util.Map;

/** Internal: RegisterService calls it when creating an account, to store its password. */
public class RegisterCredentialsOperation implements Operation {
    private final CredentialRepository credentials;
    private final PasswordHasher hasher;

    public RegisterCredentialsOperation(CredentialRepository credentials, PasswordHasher hasher) {
        this.credentials = credentials;
        this.hasher = hasher;
    }

    @Override
    public Output execute(Input input) {
        String password = input.get("password");
        if (!PasswordPolicy.isValid(password)) return Response.error(400, PasswordPolicy.REQUIREMENTS);

        Credential credential = new Credential(
                input.get("userId"), input.get("username"), input.get("email"), hasher.hash(password));
        credentials.save(credential);
        return Response.created(Map.of("userId", credential.userId()));
    }
}
