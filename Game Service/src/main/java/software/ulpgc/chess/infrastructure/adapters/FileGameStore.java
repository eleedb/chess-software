package software.ulpgc.chess.infrastructure.adapters;

import software.ulpgc.chess.architecture.domain.exception.GameNotFoundException;
import software.ulpgc.chess.architecture.ports.GameStore;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

public class FileGameStore implements GameStore {
    private final File root;

    public FileGameStore(File root) {
        this.root = root;
    }

    @Override
    public String load(String id) {
        Path path = toFile(id).toPath();
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new GameNotFoundException(id);
        }
    }

    @Override
    public void save(String id, String game) {
        try {
            Path target = toFile(id).toPath();
            Files.createDirectories(target.getParent());
            Files.writeString(target, game, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private File toFile(String id) {
        String safe = UUID.fromString(id).toString();
        File current = this.root;
        for (int i = 0; i < 9; i += 3)
            current = new File(current, safe.substring(0, i + 3)); // usa el id ya validado
        return new File(current, safe + ".json");
    }
}