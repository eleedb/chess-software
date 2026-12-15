package software.ulpgc.authentication.infrastructure.adapters.http;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.javalin.http.Context;
import software.ulpgc.authentication.architecture.Operation;

/** Looks up each value in the path, the query or the JSON body. The session token comes from "Authorization: Bearer ...". */
public class JavalinContextInput implements Operation.Input {
    private final Context context;
    private JsonObject body;

    public JavalinContextInput(Context context) {
        this.context = context;
    }

    @Override
    public String get(String key) {
        if (key.equals(SESSION_TOKEN)) return bearerToken();
        if (context.pathParamMap().containsKey(key)) return context.pathParam(key);
        if (context.queryParam(key) != null) return context.queryParam(key);
        JsonElement value = body().get(key);
        return value == null ? null : value.getAsString();
    }

    private String bearerToken() {
        String header = context.header("Authorization");
        return header != null && header.startsWith("Bearer ") ? header.substring("Bearer ".length()) : null;
    }

    private JsonObject body() {
        if (body == null)
            body = context.body().isBlank() ? new JsonObject() : JsonParser.parseString(context.body()).getAsJsonObject();
        return body;
    }
}
