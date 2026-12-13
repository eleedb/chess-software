package software.ulpgc.authentication.infrastructure.adapters.persistence;

import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;

import java.util.Optional;

public class JsonFileCredentialRepository implements CredentialRepository {
    private final JsonFileStore<Credential> store;

    public JsonFileCredentialRepository(JsonFileStore<Credential> store) {
        this.store = store;
    }

    @Override
    public Optional<Credential> findByUserId(String userId) {
        return store.get(userId);
    }

    @Override
    public Optional<Credential> findByLogin(String login) {
        return store.findFirst(c -> c.identifiedBy(login));
    }

    @Override
    public Optional<Credential> findByEmail(String email) {
        return store.findFirst(c -> c.email().equalsIgnoreCase(email));
    }

    @Override
    public void save(Credential credential) {
        store.put(credential.userId(), credential);
    }

    @Override
    public void remove(String userId) {
        store.remove(userId);
    }
}
