package software.ulpgc.authentication.infrastructure.adapters.persistence;

import software.ulpgc.authentication.architecture.model.Session;
import software.ulpgc.authentication.architecture.ports.SessionRepository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Las sesiones son efímeras: si el servicio se reinicia, los usuarios vuelven a hacer login. */
public class InMemorySessionRepository implements SessionRepository {
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    @Override
    public void save(Session session) {
        sessions.put(session.token(), session);
    }

    @Override
    public Optional<Session> find(String token) {
        return Optional.ofNullable(sessions.get(token));
    }

    @Override
    public void remove(String token) {
        sessions.remove(token);
    }

    @Override
    public void removeAllOf(String userId) {
        sessions.values().removeIf(s -> s.userId().equals(userId));
    }
}
