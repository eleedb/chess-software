package software.ulpgc.chess.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.http.Context;
import io.javalin.http.Handler;
import software.ulpgc.chess.architecture.Operation;

/** Runs an operation with the request parameters and returns its result as JSON. */
public class OperationHandler implements Handler {
    private final Operation operation;
    private final Gson gson;

    public OperationHandler(Operation operation, Gson gson) {
        this.operation = operation;
        this.gson = gson;
    }

    @Override
    public void handle(Context ctx) {
        Operation.Output output = operation.execute(new JavalinContextInput(ctx));
        ctx.status(output.status()).contentType("application/json").result(gson.toJson(output.body()));
    }
}
