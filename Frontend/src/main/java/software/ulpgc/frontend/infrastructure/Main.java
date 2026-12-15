package software.ulpgc.frontend.infrastructure;

import software.ulpgc.frontend.infrastructure.http.HttpBackend;
import software.ulpgc.frontend.infrastructure.mock.MockBackend;
import software.ulpgc.frontend.infrastructure.web.UserSession;
import software.ulpgc.frontend.infrastructure.web.WebServer;

import java.util.function.Function;

/**
 * Frontend: a web server that generates the pages in Java. With the {@code --mock} argument it works without any
 * service, against an automatic rival. This is the only place that chooses the adapter.
 */
public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7075"));
        String backendUrl = System.getenv().getOrDefault("BACKEND_URL", "http://localhost");
        boolean mock = args.length > 0 && args[0].equals("--mock");

        new WebServer(mock ? mockSession() : httpSession(backendUrl)).start(port);
    }

    /** Each browser has its own adapter, because each one logs in as a different user. */
    private static Function<String, UserSession> httpSession(String backendUrl) {
        return browserIp -> {
            HttpBackend backend = new HttpBackend(backendUrl, browserIp);
            return new UserSession(backend.accounts(), backend.rooms(), backend);
        };
    }

    private static Function<String, UserSession> mockSession() {
        return browserIp -> {
            MockBackend backend = new MockBackend(900);
            return new UserSession(backend, backend, backend);
        };
    }
}
