package software.ulpgc.chess.infrastructure.adapters.http;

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
        String q = context.queryParam(key);
        return q != null ? q : context.formParam(key);
    }
}