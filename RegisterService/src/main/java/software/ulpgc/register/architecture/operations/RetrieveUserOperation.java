package software.ulpgc.register.architecture.operations;

import software.ulpgc.register.architecture.Operation;
import software.ulpgc.register.architecture.Response;
import software.ulpgc.register.architecture.ports.UserRepository;

import java.util.Map;

/** Perfil público de un usuario (sin email). Lo usa también PlayerService para comprobar que existe. */
public class RetrieveUserOperation implements Operation {
    private final UserRepository users;

    public RetrieveUserOperation(UserRepository users) {
        this.users = users;
    }

    @Override
    public Output execute(Input input) {
        String id = input.get("id");
        if (id == null) return Response.error(400, "Falta id");
        return users.findById(id)
                .<Output>map(u -> Response.ok(Map.of(
                        "id", u.id(),
                        "username", u.username(),
                        "registeredAt", u.registeredAt().toString())))
                .orElseGet(() -> Response.error(404, "Usuario no encontrado"));
    }
}
