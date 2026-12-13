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

/** Un fichero JSON por partida: {"id": ..., "moves": ["e2e4", ...], "endReason": ..., "winner": ...}. */
public class FileGameRepository implements GameRepository {
    private final Path folder;
    private final Gson gson = new Gson();

    public FileGameRepository(Path folder) {
        this.folder = folder;
    }

    @Override
    public Optional<StoredGame> load(String id) {
        try {
            Path file = fileOf(id);
            return Files.exists(file) ? Optional.of(gson.fromJson(Files.readString(file), StoredGame.class)) : Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void save(StoredGame game) {
        try {
            Files.createDirectories(folder);
            Files.writeString(fileOf(game.id()), gson.toJson(game));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** El id llega en la URL: exigir que sea un UUID impide que se use para leer otros ficheros del disco. */
    private Path fileOf(String id) {
        return folder.resolve(UUID.fromString(id) + ".json");
    }
}
