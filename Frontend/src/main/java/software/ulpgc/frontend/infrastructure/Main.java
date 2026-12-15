package software.ulpgc.frontend.infrastructure;

import software.ulpgc.frontend.infrastructure.http.HttpBackend;
import software.ulpgc.frontend.infrastructure.mock.MockBackend;
import software.ulpgc.frontend.infrastructure.web.UserSession;
import software.ulpgc.frontend.infrastructure.web.WebServer;

import java.util.function.Function;

/**
 * Frontend: un servidor web que genera las páginas en Java. Con el argumento {@code --mock} funciona sin ningún
 * servicio, contra un rival automático. Es el único sitio que elige el adaptador.
 */
public class Main {
    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7075"));
        String backendUrl = System.getenv().getOrDefault("BACKEND_URL", "http://localhost");
        boolean mock = args.length > 0 && args[0].equals("--mock");

        new WebServer(mock ? mockSession() : httpSession(backendUrl)).start(port);
    }

    /** Cada navegador tiene su propio adaptador, porque cada uno entra con un usuario distinto. */
    private static Function<String, UserSession> httpSession(String backendUrl) {
        return browserIp -> {
            HttpBackend backend = new HttpBackend(backendUrl, browserIp);
            return new UserSession(backend, backend, backend);
        };
    }

    private static Function<String, UserSession> mockSession() {
        return browserIp -> {
            MockBackend backend = new MockBackend(900);
            return new UserSession(backend, backend, backend);
        };
    }
}
