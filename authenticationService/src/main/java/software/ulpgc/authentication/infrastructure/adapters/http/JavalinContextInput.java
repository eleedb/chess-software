package software.ulpgc.authentication.infrastructure.adapters.http;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.javalin.http.Context;
import software.ulpgc.authentication.architecture.Operation;

/**
 * Adapta un Context de Javalin al Input de una operación.
 * Busca la clave, por este orden, en: parámetros de ruta, query, cuerpo JSON y formulario.
 * La clave {@link Operation.Input#SESSION_TOKEN} se obtiene de la cabecera "Authorization: Bearer ...".
 */
public class JavalinContextInput implements Operation.Input {
    private static final String BEARER = "Bearer ";
    private final Context context;
    private JsonObject jsonBody;
    private boolean bodyParsed;

    public JavalinContextInput(Context context) {
        this.context = context;
    }

    @Override
    public String get(String key) {
        if (SESSION_TOKEN.equals(key)) return bearerToken();
        if (context.pathParamMap().containsKey(key)) return context.pathParam(key);
        String value = context.queryParam(key);
        if (value != null) return value;
        value = jsonValue(key);
        if (value != null) return value;
        return isForm() ? context.formParam(key) : null;
    }

    private String bearerToken() {
        String header = context.header("Authorization");
        if (header == null || !header.startsWith(BEARER)) return null;
        String token = header.substring(BEARER.length()).trim();
        return token.isEmpty() ? null : token;
    }

    private String jsonValue(String key) {
        JsonObject body = jsonBody();
        if (body == null) return null;
        JsonElement element = body.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
    }

    private JsonObject jsonBody() {
        if (!bodyParsed) {
            bodyParsed = true;
            String contentType = context.contentType();
            if (contentType != null && contentType.contains("json")) {
                try {
                    JsonElement parsed = JsonParser.parseString(context.body());
                    if (parsed.isJsonObject()) jsonBody = parsed.getAsJsonObject();
                } catch (JsonParseException ignored) {
                    jsonBody = null;
                }
            }
        }
        return jsonBody;
    }

    private boolean isForm() {
        String contentType = context.contentType();
        return contentType != null
                && (contentType.contains("x-www-form-urlencoded") || contentType.contains("multipart/form-data"));
    }
}
