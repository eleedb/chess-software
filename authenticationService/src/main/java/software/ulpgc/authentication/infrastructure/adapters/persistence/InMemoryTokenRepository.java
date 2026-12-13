package software.ulpgc.authentication.infrastructure.adapters.persistence;

import software.ulpgc.authentication.architecture.model.Token;
import software.ulpgc.authentication.architecture.ports.TokenRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Los tokens viven en memoria: si el servicio se reinicia, hay que volver a iniciar sesión. */
public class InMemoryTokenRepository implements TokenRepository {
    private final Map<String, Token> tokens = new HashMap<>();

    @Override
    public synchronized void save(Token token) {
        tokens.put(token.value(), token);
    }

    @Override
    public synchronized Optional<Token> find(String value) {
        return Optional.ofNullable(tokens.get(value));
    }

    @Override
    public synchronized void remove(String value) {
        tokens.remove(value);
    }

    @Override
    public synchronized void removeAllOf(String userId) {
        tokens.values().removeIf(token -> token.userId().equals(userId));
    }
}
