package software.ulpgc.authentication.infrastructure.adapters.persistence;

import software.ulpgc.authentication.architecture.model.PasswordResetToken;
import software.ulpgc.authentication.architecture.ports.PasswordResetTokenRepository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryPasswordResetTokenRepository implements PasswordResetTokenRepository {
    private final Map<String, PasswordResetToken> tokens = new ConcurrentHashMap<>();

    @Override
    public void save(PasswordResetToken token) {
        tokens.put(token.token(), token);
    }

    @Override
    public Optional<PasswordResetToken> find(String token) {
        return Optional.ofNullable(tokens.get(token));
    }

    @Override
    public void remove(String token) {
        tokens.remove(token);
    }

    @Override
    public void removeAllOf(String userId) {
        tokens.values().removeIf(t -> t.userId().equals(userId));
    }
}
