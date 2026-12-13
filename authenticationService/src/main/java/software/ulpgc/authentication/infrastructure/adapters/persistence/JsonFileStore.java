package software.ulpgc.authentication.infrastructure.adapters.persistence;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Colección clave-valor guardada en un fichero JSON. Se mantiene en memoria y se reescribe en cada cambio. */
public class JsonFileStore<T> {
    private final Path file;
    private final Gson gson;
    private final Type type;
    private final Map<String, T> items;

    public JsonFileStore(Path file, Class<T> itemClass, Gson gson) {
        this.file = file.toAbsolutePath();
        this.gson = gson;
        this.type = TypeToken.getParameterized(LinkedHashMap.class, String.class, itemClass).getType();
        this.items = load();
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

    public synchronized void put(String key, T value) {
        items.put(key, value);
        save();
    }

    public synchronized boolean putIfAbsent(String key, T value) {
        if (items.containsKey(key)) return false;
        put(key, value);
        return true;
    }

    public synchronized void remove(String key) {
        items.remove(key);
        save();
    }

    private Map<String, T> load() {
        try {
            return Files.exists(file) ? gson.fromJson(Files.readString(file), type) : new LinkedHashMap<>();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, gson.toJson(items, type));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
