package software.ulpgc.authentication.architecture.ports;

import software.ulpgc.authentication.architecture.model.Credential;

import java.util.Optional;

public interface CredentialRepository {
    Optional<Credential> findByUserId(String userId);

    /** Busca por nombre de usuario o por email. */
    Optional<Credential> findByLogin(String login);

    Optional<Credential> findByEmail(String email);

    void save(Credential credential);

    void remove(String userId);
}
