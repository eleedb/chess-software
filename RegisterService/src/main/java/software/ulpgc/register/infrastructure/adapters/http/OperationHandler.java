package software.ulpgc.register.infrastructure.adapters.http;

import com.google.gson.Gson;
import io.javalin.http.Context;
import io.javalin.http.Handler;
import software.ulpgc.register.architecture.Operation;
import software.ulpgc.register.architecture.Response;
import software.ulpgc.register.architecture.domain.exception.ServiceUnavailableException;

/** Runs an operation with the data of the HTTP request and returns its result as JSON. */
public class OperationHandler implements Handler {
    private final Operation operation;
    private final Gson gson;

    public OperationHandler(Operation operation, Gson gson) {
        this.operation = operation;
        this.gson = gson;
    }

    @Override
    public void handle(Context ctx) {
        Operation.Output output = execute(ctx);
        ctx.status(output.status());
        if (output.body() != null) ctx.contentType("application/json").result(gson.toJson(output.body()));
    }

    private Operation.Output execute(Context ctx) {
        try {
            return operation.execute(new JavalinContextInput(ctx));
        } catch (ServiceUnavailableException e) {
            return Response.error(503, "Service unavailable, please try again later");
        }
    }
}
