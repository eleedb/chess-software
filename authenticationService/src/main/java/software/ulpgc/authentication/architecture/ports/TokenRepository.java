package software.ulpgc.authentication.architecture.ports;

import software.ulpgc.authentication.architecture.model.Token;

import java.util.Optional;

public interface TokenRepository {
    void save(Token token);

    Optional<Token> find(String value);

    void remove(String value);

    void removeAllOf(String userId);
}
