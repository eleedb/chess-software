package software.ulpgc.register.infrastructure.adapters.json;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

import java.time.Instant;

/** Gson no sabe convertir Instant por sí solo: lo guardamos como texto ISO-8601 ("2025-01-31T10:00:00Z"). */
public final class GsonFactory {
    private GsonFactory() {}

    public static Gson create() {
        return new GsonBuilder()
                .registerTypeAdapter(Instant.class,
                        (JsonSerializer<Instant>) (instant, type, context) -> new JsonPrimitive(instant.toString()))
                .registerTypeAdapter(Instant.class,
                        (JsonDeserializer<Instant>) (json, type, context) -> Instant.parse(json.getAsString()))
                .create();
    }
}
