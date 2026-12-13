package software.ulpgc.authentication.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.http.Context;
import io.javalin.http.Handler;
import software.ulpgc.authentication.architecture.Operation;

/** Ejecuta una operación con los datos de la petición HTTP y devuelve su resultado como JSON. */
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
        ctx.status(output.status());
        if (output.body() != null) ctx.contentType("application/json").result(gson.toJson(output.body()));
    }
}
