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
 * One JSON file per game: {"id": ..., "moves": ["e2e4", ...], "endReason": ..., "winner": ...}.
 * They are spread over subfolders by the start of the id, to avoid having thousands of files in a single one.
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

    /** The id comes in the URL: requiring a UUID prevents it from being used to read other files on the disk. */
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

    /** Where games were stored when they were all in the same folder. */
    private Path ungroupedFileOf(String id) {
        return folder.resolve(id + ".json");
    }
}
