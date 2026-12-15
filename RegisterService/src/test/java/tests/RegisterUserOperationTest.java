package tests;

import org.junit.jupiter.api.Test;
import software.ulpgc.register.architecture.Operation;
import software.ulpgc.register.architecture.domain.exception.CredentialsRejectedException;
import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;
import software.ulpgc.register.architecture.model.User;
import software.ulpgc.register.architecture.operations.RegisterUserOperation;
import software.ulpgc.register.architecture.ports.CredentialsGateway;
import software.ulpgc.register.architecture.ports.UserRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Creating an account, with the repository in memory and a simulated AuthenticationService that can fail. */
class RegisterUserOperationTest {
    private final Map<String, User> users = new HashMap<>();
    private RuntimeException credentialsFailure; // null = AuthenticationService works

    private final RegisterUserOperation register = new RegisterUserOperation(new InMemoryUsers(), new FakeCredentials());

    @Test void savesTheAccount() {
        assertThat(register("ana", "ana@example.com").status()).isEqualTo(201);
        assertThat(users.values()).singleElement().extracting(User::username).isEqualTo("ana");
    }

    @Test void rejectsAnInvalidEmail() {
        assertThat(register("ana", "not-an-email").status()).isEqualTo(400);
        assertThat(users).isEmpty();
    }

    @Test void rejectsARepeatedUsername() {
        register("ana", "ana@example.com");
        assertThat(register("ANA", "other@example.com").status()).isEqualTo(409);
        assertThat(users).hasSize(1);
    }

    @Test void undoesTheAccountIfAuthenticationServiceIsDown() {
        credentialsFailure = new ServiceUnavailableException("authentication");
        assertThatThrownBy(() -> register("ana", "ana@example.com")).isSameAs(credentialsFailure);
        assertThat(users).isEmpty();
    }

    @Test void undoesTheAccountIfThePasswordIsRejected() {
        credentialsFailure = new CredentialsRejectedException("Weak password");
        assertThat(register("ana", "ana@example.com").status()).isEqualTo(400);
        assertThat(users).isEmpty();
    }

    private Operation.Output register(String username, String email) {
        return register.execute(Map.of("username", username, "email", email, "password", "secret1234")::get);
    }

    private class InMemoryUsers implements UserRepository {
        public Optional<User> findById(String id) { return Optional.ofNullable(users.get(id)); }
        public boolean add(User user) {
            if (users.values().stream().anyMatch(user::conflictsWith)) return false;
            users.put(user.id(), user);
            return true;
        }
        public void remove(String id) { users.remove(id); }
    }

    private class FakeCredentials implements CredentialsGateway {
        public void register(String userId, String username, String email, String password) {
            if (credentialsFailure != null) throw credentialsFailure;
        }
        public void remove(String userId) {}
    }
}
