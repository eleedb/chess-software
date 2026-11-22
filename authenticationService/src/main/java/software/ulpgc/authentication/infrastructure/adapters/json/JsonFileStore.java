package software.ulpgc.authentication.infrastructure.adapters.json;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Colección clave-valor persistida en un único fichero JSON.
 * Mantiene una copia en memoria y reescribe el fichero de forma atómica en cada cambio.
 */
public class JsonFileStore<T> {
    private final Path file;
    private final Gson gson;
    private final Type type;
    private final Map<String, T> items = new LinkedHashMap<>();

    public JsonFileStore(Path file, Class<T> itemClass, Gson gson) {
        this.file = file.toAbsolutePath();
        this.gson = gson;
        this.type = TypeToken.getParameterized(LinkedHashMap.class, String.class, itemClass).getType();
        load();
    }

    public synchronized Optional<T> get(String key) {
        return Optional.ofNullable(items.get(key));
    }

    public synchronized Optional<T> findFirst(Predicate<T> condition) {
        return items.values().stream().filter(condition).findFirst();
    }

    public synchronized List<T> findAll(Predicate<T> condition) {
        return items.values().stream().filter(condition).toList();
    }

    public synchronized List<T> values() {
        return List.copyOf(items.values());
    }

    public synchronized void put(String key, T value) {
        items.put(key, value);
        flush();
    }

    /** Inserta solo si la clave no existe. Devuelve false si ya existía. */
    public synchronized boolean putIfAbsent(String key, T value) {
        if (items.containsKey(key)) return false;
        put(key, value);
        return true;
    }

    public synchronized boolean remove(String key) {
        boolean removed = items.remove(key) != null;
        if (removed) flush();
        return removed;
    }

    private void load() {
        if (!Files.exists(file)) return;
        try {
            Map<String, T> stored = gson.fromJson(Files.readString(file, StandardCharsets.UTF_8), type);
            if (stored != null) items.putAll(stored);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer " + file, e);
        }
    }

    private void flush() {
        try {
            Path parent = file.getParent();
            Files.createDirectories(parent);
            Path temp = Files.createTempFile(parent, file.getFileName().toString(), ".tmp");
            Files.writeString(temp, gson.toJson(items, type), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo escribir " + file, e);
        }
    }
}
