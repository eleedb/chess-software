package software.ulpgc.authentication.architecture.ports;

import software.ulpgc.authentication.architecture.model.Credential;

import java.util.Optional;

public interface CredentialRepository {
    Optional<Credential> findByUserId(String userId);

    /** Busca por nombre de usuario o por email (sin distinguir mayúsculas). */
    Optional<Credential> findByLogin(String login);

    /** Añade la credencial si no hay otra con el mismo userId, username o email. */
    boolean add(Credential credential);

    void update(Credential credential);

    boolean remove(String userId);
}
