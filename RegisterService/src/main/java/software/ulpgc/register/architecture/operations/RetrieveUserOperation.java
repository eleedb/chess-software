package software.ulpgc.register.architecture.operations;

import software.ulpgc.register.architecture.Operation;
import software.ulpgc.register.architecture.Response;
import software.ulpgc.register.architecture.ports.UserRepository;

import java.util.Map;

/** Perfil público de un usuario (sin el email). */
public class RetrieveUserOperation implements Operation {
    private final UserRepository users;

    public RetrieveUserOperation(UserRepository users) {
        this.users = users;
    }

    @Override
    public Output execute(Input input) {
        return users.findById(input.get("id"))
                .<Output>map(user -> Response.ok(Map.of(
                        "id", user.id(),
                        "username", user.username(),
                        "registeredAt", user.registeredAt().toString())))
                .orElse(Response.error(404, "Usuario no encontrado"));
    }
}
