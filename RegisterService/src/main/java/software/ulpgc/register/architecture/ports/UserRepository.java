package software.ulpgc.register.architecture.ports;

import software.ulpgc.register.architecture.model.User;

import java.util.Optional;

public interface UserRepository {
    Optional<User> findById(String id);

    /** Devuelve false si ya existe otro usuario con el mismo nombre o email. */
    boolean add(User user);

    void remove(String id);
}
