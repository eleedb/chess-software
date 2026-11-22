package software.ulpgc.register.architecture.ports;

import software.ulpgc.register.architecture.model.User;

import java.util.Optional;

public interface UserRepository {
    Optional<User> findById(String id);

    /** Añade el usuario si no existe otro con el mismo id, username o email. */
    boolean add(User user);

    boolean remove(String id);
}
