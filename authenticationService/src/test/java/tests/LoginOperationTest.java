package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.authentication.architecture.Operation;
import software.ulpgc.authentication.architecture.model.Credential;
import software.ulpgc.authentication.architecture.model.Token;
import software.ulpgc.authentication.architecture.operations.LoginOperation;
import software.ulpgc.authentication.architecture.ports.CredentialRepository;
import software.ulpgc.authentication.architecture.ports.PasswordHasher;
import software.ulpgc.authentication.architecture.ports.TokenRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Login with the ports replaced by in-memory test doubles. */
class LoginOperationTest {
    private static final Credential ANA = new Credential("id-ana", "ana", "ana@example.com", "hash:secret1234");

    private final Map<String, Token> sessions = new HashMap<>();
    private final LoginOperation login = new LoginOperation(new OnlyAna(), new InMemorySessions(), new FakeHasher());

    @Test void correctPasswordOpensASession() {
        Operation.Output output = login("ana", "secret1234");

        assertThat(output.status()).isEqualTo(200);
        assertThat(sessions.values()).singleElement().extracting(Token::userId).isEqualTo("id-ana");
    }

    @Test void wrongPasswordFailsWithoutOpeningASession() {
        assertThat(login("ana", "otra5678").status()).isEqualTo(401);
        assertThat(sessions).isEmpty();
    }

    @Test void unknownUserGetsTheSameErrorAsAWrongPassword() {
        assertThat(login("nobody", "secret1234")).isEqualTo(login("ana", "otra5678"));
    }

    private Operation.Output login(String username, String password) {
        return login.execute(Map.of("username", username, "password", password)::get);
    }

    private static class OnlyAna implements CredentialRepository {
        public Optional<Credential> findByUserId(String userId) { return Optional.of(ANA).filter(c -> c.userId().equals(userId)); }
        public Optional<Credential> findByLogin(String login) { return Optional.of(ANA).filter(c -> c.identifiedBy(login)); }
        public Optional<Credential> findByEmail(String email) { return Optional.of(ANA).filter(c -> c.email().equals(email)); }
        public void save(Credential credential) {}
        public void remove(String userId) {}
    }

    private class InMemorySessions implements TokenRepository {
        public void save(Token token) { sessions.put(token.value(), token); }
        public Optional<Token> find(String value) { return Optional.ofNullable(sessions.get(value)); }
        public void remove(String value) { sessions.remove(value); }
        public void removeAllOf(String userId) { sessions.values().removeIf(token -> token.userId().equals(userId)); }
    }

    private static class FakeHasher implements PasswordHasher {
        public String hash(String rawPassword) { return "hash:" + rawPassword; }
        public boolean matches(String rawPassword, String storedHash) { return hash(rawPassword).equals(storedHash); }
    }
}
