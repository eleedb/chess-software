package software.ulpgc.authentication.infrastructure.adapters.persistence;

import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.infrastructure.adapters.json.JsonFileStore;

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
    public boolean add(Credential credential) {
        synchronized (store) {
            boolean taken = store.findFirst(c -> c.userId().equals(credential.userId())
                    || c.identifiedBy(credential.username()) || c.identifiedBy(credential.email())).isPresent();
            if (taken) return false;
            store.put(credential.userId(), credential);
            return true;
        }
    }

    @Override
    public void update(Credential credential) {
        store.put(credential.userId(), credential);
    }

    @Override
    public boolean remove(String userId) {
        return store.remove(userId);
    }
}
