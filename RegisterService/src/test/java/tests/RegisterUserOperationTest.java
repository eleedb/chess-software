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

/** El alta de una cuenta, con el repositorio en memoria y un AuthenticationService simulado que puede fallar. */
class RegisterUserOperationTest {
    private final Map<String, User> users = new HashMap<>();
    private RuntimeException credentialsFailure; // null = AuthenticationService funciona

    private final RegisterUserOperation register = new RegisterUserOperation(new InMemoryUsers(), new FakeCredentials());

    @Test void savesTheAccount() {
        assertThat(register("ana", "ana@example.com").status()).isEqualTo(201);
        assertThat(users.values()).singleElement().extracting(User::username).isEqualTo("ana");
    }

    @Test void rejectsAnInvalidEmail() {
        assertThat(register("ana", "no-es-un-email").status()).isEqualTo(400);
        assertThat(users).isEmpty();
    }

    @Test void rejectsARepeatedUsername() {
        register("ana", "ana@example.com");
        assertThat(register("ANA", "otra@example.com").status()).isEqualTo(409);
        assertThat(users).hasSize(1);
    }

    @Test void undoesTheAccountIfAuthenticationServiceIsDown() {
        credentialsFailure = new ServiceUnavailableException("authentication");
        assertThatThrownBy(() -> register("ana", "ana@example.com")).isSameAs(credentialsFailure);
        assertThat(users).isEmpty();
    }

    @Test void undoesTheAccountIfThePasswordIsRejected() {
        credentialsFailure = new CredentialsRejectedException("Contraseña débil");
        assertThat(register("ana", "ana@example.com").status()).isEqualTo(400);
        assertThat(users).isEmpty();
    }

    private Operation.Output register(String username, String email) {
        return register.execute(Map.of("username", username, "email", email, "password", "clave1234")::get);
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
