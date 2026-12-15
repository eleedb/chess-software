package software.ulpgc.register.architecture.ports;

import software.ulpgc.register.architecture.model.User;

import java.util.Optional;

public interface UserRepository {
    Optional<User> findById(String id);

    /** Returns false if another user already has the same name or email. */
    boolean add(User user);

    void remove(String id);
}
