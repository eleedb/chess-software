package software.ulpgc.authentication.architecture.ports;

import software.ulpgc.authentication.architecture.model.Session;

import java.util.Optional;

public interface SessionRepository {
    void save(Session session);

    Optional<Session> find(String token);

    void remove(String token);

    void removeAllOf(String userId);
}
