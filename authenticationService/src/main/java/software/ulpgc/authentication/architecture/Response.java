package software.ulpgc.authentication.architecture;

import java.util.Map;

/**
 * Respuesta de una operación. No sabe nada de JSON: la serialización es cosa de la infraestructura.
 */
public record Response(int status, Object body) implements Operation.Output {
    public static Response ok(Object body) { return new Response(200, body); }
    public static Response created(Object body) { return new Response(201, body); }
    public static Response accepted() { return new Response(202, null); }
    public static Response noContent() { return new Response(204, null); }

    public static Response error(int status, String message) {
        return new Response(status, Map.of("error", message == null ? "" : message));
    }
}
