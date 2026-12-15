package software.ulpgc.chess.infrastructure.adapters.persistence;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.domain.live.StoredGame;
import software.ulpgc.chess.architecture.ports.GameRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

/**
 * Un fichero JSON por partida: {"id": ..., "moves": ["e2e4", ...], "endReason": ..., "winner": ...}.
 * Se reparten en subcarpetas según el comienzo del id para no juntar miles de ficheros en una sola.
 */
public class FileGameRepository implements GameRepository {
    private final Path folder;
    private final Gson gson = new Gson();

    public FileGameRepository(Path folder) {
        this.folder = folder;
    }

    @Override
    public Optional<StoredGame> load(String id) {
        Optional<String> validId = validated(id);
        if (validId.isEmpty()) return Optional.empty();
        try {
            Path file = fileOf(validId.get());
            if (!Files.exists(file)) file = ungroupedFileOf(validId.get());
            return Files.exists(file) ? Optional.of(gson.fromJson(Files.readString(file), StoredGame.class)) : Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void save(StoredGame game) {
        try {
            Path file = fileOf(UUID.fromString(game.id()).toString());
            Files.createDirectories(file.getParent());
            Files.writeString(file, gson.toJson(game));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** El id llega en la URL: exigir que sea un UUID impide que se use para leer otros ficheros del disco. */
    private static Optional<String> validated(String id) {
        try {
            return Optional.of(UUID.fromString(id).toString());
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Path fileOf(String id) {
        return folder.resolve(id.substring(0, 3)).resolve(id.substring(0, 6)).resolve(id.substring(0, 9)).resolve(id + ".json");
    }

    /** Donde se guardaban las partidas cuando iban todas en la misma carpeta. */
    private Path ungroupedFileOf(String id) {
        return folder.resolve(id + ".json");
    }
}
