package software.ulpgc.chess.infrastructure;

import io.javalin.Javalin;
import io.javalin.http.Context;
import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.operations.CreateGameOperation;
import software.ulpgc.chess.architecture.operations.RetrieveGameOperation;
import software.ulpgc.chess.architecture.operations.UpdateGameOperation;
import software.ulpgc.chess.architecture.ports.GameCodec;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.infrastructure.adapters.FileGameStore;
import software.ulpgc.chess.infrastructure.adapters.JavalinContextInput;
import software.ulpgc.chess.infrastructure.adapters.JsonGameCodec;

import java.io.File;

public class Main {
    public static void main(String[] args) {
        GameStore store = new FileGameStore(new File("games"));
        GameCodec codec = new JsonGameCodec();
        Operation create = new CreateGameOperation(store, codec);
        Operation retrieve = new RetrieveGameOperation(store);
        Operation update = new UpdateGameOperation(store, codec);

        Javalin.create(config -> {
            config.routes.post("/api/games", ctx -> run(create, ctx));
            config.routes.get("/api/games/{id}", ctx -> run(retrieve, ctx));
            config.routes.post("/api/games/{id}/moves", ctx -> run(update, ctx));
        }).start(8080);
    }

    private static void run(Operation op, Context ctx) {
        Operation.Output out = op.execute(new JavalinContextInput(ctx));
        ctx.status(out.status()).contentType("application/json").result(out.result());
    }
}