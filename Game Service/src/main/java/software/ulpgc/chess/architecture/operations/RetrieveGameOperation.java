package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.ports.GameStore;

public class RetrieveGameOperation implements Operation {
    private final GameStore store;

    public RetrieveGameOperation(GameStore store) {
        this.store = store;
    }

    @Override
    public Output execute(Input input) {
        String id = input.get("id");
        if (id == null || id.isBlank()) {
            return new Output() {
                @Override
                public int status() { return 400; }
                @Override
                public byte[] result() { return "Missing id".getBytes(); }
            };
        }
        try {
            byte[] data = store.load(id).getBytes();
            return output(200, data);
        } catch (RuntimeException e) {
            return output(404, "Game not found".getBytes());
        }
    }

    private Output output(int code, byte[] data) {
        return new Output() {

            @Override
            public int status() {
                return code;
            }

            @Override
            public byte[] result() {
                return data;
            }
        };
    }
}