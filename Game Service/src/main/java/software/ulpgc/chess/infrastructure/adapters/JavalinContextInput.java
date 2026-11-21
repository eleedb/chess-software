package software.ulpgc.chess.infrastructure.adapters;

import software.ulpgc.chess.architecture.Operation;

import io.javalin.http.Context;

public class JavalinContextInput implements Operation.Input {
    private final Context context;

    public JavalinContextInput(Context context) {
        this.context = context;
    }

    @Override
    public String get(String key) {
        if (context.pathParamMap().containsKey(key)) return context.pathParam(key);
        if (context.queryParam(key) != null) return context.queryParam(key);
        if (context.formParam(key) != null) return context.formParam(key);
        return null;
    }
}