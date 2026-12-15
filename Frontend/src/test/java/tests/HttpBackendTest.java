package tests;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.frontend.architecture.exception.BackendException;
import software.ulpgc.frontend.architecture.exception.NotFoundException;
import software.ulpgc.frontend.architecture.exception.UnauthorizedException;
import software.ulpgc.frontend.architecture.model.Room;
import software.ulpgc.frontend.infrastructure.http.HttpBackend;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The HTTP adapter against a local server that answers the same as the services. */
class HttpBackendTest {
    private HttpServer server;
    private HttpBackend backend;
    private String authorization, userIp, query;

    @BeforeEach void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        answer("/api/auth/login", 200, "{\"token\":\"t-1\",\"userId\":\"id-ana\",\"username\":\"ana\"}");
        answer("/api/matches/rooms", 201, "{\"code\":\"AB12\",\"status\":\"WAITING\"}");
        answer("/api/matches/rooms/ZZZZ", 404, "{\"error\":\"Room not found\"}");
        answer("/api/matches/rooms/AAAA", 401, "{\"error\":\"You need to log in\"}");
        answer("/api/matches/rooms/BBBB", 503, "<html>nginx</html>");
        answer("/api/games/g-1", 200, "{\"pgn\":\"1. e4 *\"}");
        server.start();
        backend = new HttpBackend("http://127.0.0.1:" + server.getAddress().getPort(), "10.0.0.7");
    }

    @AfterEach void stop() {
        server.stop(0);
    }

    @Test void afterLoginTheRequestsCarryTheToken() {
        assertThat(backend.accounts().login("ana", "secret1234").userId()).isEqualTo("id-ana");
        assertThat(backend.rooms().open()).isEqualTo(new Room("AB12", Room.Status.WAITING, null));
        assertThat(authorization).isEqualTo("Bearer t-1");
        assertThat(userIp).isEqualTo("10.0.0.7");
    }

    @Test void errorsBecomeExceptionsWithTheMessageOfTheServer() {
        assertThatThrownBy(() -> backend.rooms().find("ZZZZ")).isInstanceOf(NotFoundException.class).hasMessage("Room not found");
        assertThatThrownBy(() -> backend.rooms().find("AAAA")).isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> backend.rooms().find("BBBB")).isInstanceOf(BackendException.class).hasMessage("HTTP error 503");
    }

    @Test void asksForThePgnWithNamesAndDate() {
        assertThat(backend.rooms().pgnOf("g-1", "ana & eva", "bea", LocalDate.of(2026, 12, 15))).isEqualTo("1. e4 *");
        assertThat(query).isEqualTo("format=pgn&white=ana%20%26%20eva&black=bea&date=2026-12-15");
    }

    @Test void explainsThatTheServerIsDown() {
        stop();
        assertThatThrownBy(() -> backend.rooms().find("AB12")).isInstanceOf(BackendException.class)
                .hasMessageContaining("Cannot connect");
    }

    private void answer(String path, int status, String body) {
        server.createContext(path, exchange -> {
            query = exchange.getRequestURI().getRawQuery();
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            userIp = exchange.getRequestHeaders().getFirst("X-Real-IP");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }
}
