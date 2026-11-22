package software.ulpgc.authentication.architecture.operations;

import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.Response;
import software.ulpgc.authentication.architecture.domain.exception.WeakPasswordException;
import software.ulpgc.authentication.architecture.domain.service.PasswordPolicy;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordHasher;

import java.util.Map;
import java.util.stream.Stream;

/** Uso interno (lo llama RegisterService): guarda la contraseña de una cuenta recién creada. */
public class RegisterCredentialsOperation implements Operation {
    private final CredentialRepository credentials;
    private final PasswordHasher hasher;
    private final PasswordPolicy policy;

    public RegisterCredentialsOperation(CredentialRepository credentials, PasswordHasher hasher, PasswordPolicy policy) {
        this.credentials = credentials;
        this.hasher = hasher;
        this.policy = policy;
    }

    @Override
    public Output execute(Input input) {
        String userId = input.get("userId"), username = input.get("username"),
                email = input.get("email"), password = input.get("password");
        if (Stream.of(userId, username, email, password).anyMatch(v -> v == null || v.isBlank()))
            return Response.error(400, "Faltan userId, username, email o password");
        try {
            policy.check(password);
        } catch (WeakPasswordException e) {
            return Response.error(400, e.getMessage());
        }
        Credential credential = new Credential(userId, username, email, hasher.hash(password));
        if (!credentials.add(credential)) return Response.error(409, "Ya existen credenciales para ese usuario");
        return Response.created(Map.of("userId", userId));
    }
}
