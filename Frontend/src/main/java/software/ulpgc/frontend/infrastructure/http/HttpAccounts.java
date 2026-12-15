package software.ulpgc.frontend.infrastructure.http;

import software.ulpgc.frontend.architecture.model.User;
import software.ulpgc.frontend.architecture.ports.Accounts;

import java.util.Map;

import static software.ulpgc.frontend.infrastructure.http.RestClient.encode;

/** Accounts through the REST API. The token of the session is kept in the client, which the other adapters share. */
class HttpAccounts implements Accounts {
    private record Session(String token, String userId, String username) {
    }

    private record Profile(String username) {
    }

    private final RestClient client;

    HttpAccounts(RestClient client) {
        this.client = client;
    }

    @Override
    public User login(String usernameOrEmail, String password) {
        client.useToken(null);
        Session session = client.post("/api/auth/login",
                Map.of("username", usernameOrEmail, "password", password), Session.class);
        client.useToken(session.token());
        return new User(session.userId(), session.username());
    }

    @Override
    public void logout() {
        client.post("/api/auth/logout", Map.of());
        client.useToken(null);
    }

    @Override
    public void register(String username, String email, String password) {
        client.post("/api/users", Map.of("username", username, "email", email, "password", password));
    }

    @Override
    public void delete(String userId) {
        client.delete("/api/users/" + encode(userId));
        client.useToken(null);
    }

    @Override
    public void requestPasswordReset(String email) {
        client.post("/api/auth/password/forgot", Map.of("email", email));
    }

    @Override
    public void resetPassword(String code, String newPassword) {
        client.post("/api/auth/password/reset", Map.of("token", code, "password", newPassword));
    }

    @Override
    public String usernameOf(String userId) {
        return client.get("/api/users/" + encode(userId), Profile.class).username();
    }
}
