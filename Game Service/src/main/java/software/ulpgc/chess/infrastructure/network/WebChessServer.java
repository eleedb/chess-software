package software.ulpgc.chess.infrastructure.network;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.domain.service.MoveValidator;
import software.ulpgc.chess.architecture.domain.service.rules.DrawRule;
import software.ulpgc.chess.architecture.model.File;
import software.ulpgc.chess.infrastructure.adapters.FenBoardSerializer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class WebChessServer {

    private static final int PORT = 8080;
    private static final FenBoardSerializer serializer = new FenBoardSerializer();
    private static MoveValidator rulesEngine = new MoveValidator(null, null, null);
    private static final DrawRule drawRule = new DrawRule(rulesEngine);

    private static final Map<String, RoomSession> rooms = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService timerScheduler = Executors.newScheduledThreadPool(1);

    static class RoomSession {
        final String code;
        final Room room;
        boolean whiteJoined = true;
        boolean blackJoined = false;
        int whiteTimeSeconds = 300;
        int blackTimeSeconds = 300;
        boolean gameOver = false;
        final List<String> moveHistory = new CopyOnWriteArrayList<>();
        final List<OutputStream> subscribers = new CopyOnWriteArrayList<>();

        RoomSession(String code, Room room) {
            this.code = code;
            this.room = room;
        }
    }

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/create-room", new CreateRoomHandler());
        server.createContext("/api/join-room", new JoinRoomHandler());
        server.createContext("/api/board", new BoardHandler());
        server.createContext("/api/move", new MoveHandler());
        server.createContext("/api/legal-moves", new LegalMovesHandler());
        server.createContext("/api/stream", new StreamHandler());

        server.setExecutor(Executors.newCachedThreadPool());
        server.start();

        timerScheduler.scheduleAtFixedRate(() -> {
            for (RoomSession session : rooms.values()) {
                synchronized (session) {
                    if (session.blackJoined && !session.gameOver) {
                        Game game = session.room.getGame();
                        if (game.getCurrentTurn() == Color.WHITE) {
                            session.whiteTimeSeconds = Math.max(0, session.whiteTimeSeconds - 1);
                            if (session.whiteTimeSeconds == 0) session.gameOver = true;
                        } else {
                            session.blackTimeSeconds = Math.max(0, session.blackTimeSeconds - 1);
                            if (session.blackTimeSeconds == 0) session.gameOver = true;
                        }
                    }
                }
            }
        }, 1, 1, TimeUnit.SECONDS);

        System.out.println("==================================================");
        System.out.println("🟢 SERVIDOR MULTIJUGADOR DE AJEDREZ INICIADO");
        System.out.println("👉 Abre dos pestañas en: http://localhost:" + PORT);
        System.out.println("==================================================");
    }

    private static String generateRoomCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random rnd = new Random();
        String code;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
            code = sb.toString();
        } while (rooms.containsKey(code));
        return code;
    }

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            byte[] response = getHtmlContent().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
    }

    static class CreateRoomHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String code = generateRoomCode();
            Room room = new Room("room-" + code, code, "JugadorBlancas");
            RoomSession session = new RoomSession(code, room);
            rooms.put(code, session);

            String json = String.format("{\"status\":\"ok\",\"roomCode\":\"%s\",\"playerColor\":\"WHITE\"}", code);
            sendJsonResponse(exchange, 200, json);
        }
    }

    static class JoinRoomHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            String code = getParamFromQuery(query, "code").toUpperCase().trim();

            RoomSession session = rooms.get(code);
            if (session == null) {
                sendJsonResponse(exchange, 404, "{\"status\":\"error\",\"message\":\"Sala no encontrada. Revisa el código.\"}");
                return;
            }
            if (session.blackJoined) {
                sendJsonResponse(exchange, 400, "{\"status\":\"error\",\"message\":\"La sala ya está llena (2/2 jugadores).\"}");
                return;
            }

            session.room.joinPlayer("JugadorNegras");
            session.blackJoined = true;
            broadcastState(session, false);

            String json = String.format("{\"status\":\"ok\",\"roomCode\":\"%s\",\"playerColor\":\"BLACK\"}", code);
            sendJsonResponse(exchange, 200, json);
        }
    }

    static class BoardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String code = getParamFromQuery(exchange.getRequestURI().getQuery(), "room").toUpperCase();
            RoomSession session = rooms.get(code);
            if (session == null) {
                sendJsonResponse(exchange, 404, "{\"status\":\"error\",\"message\":\"Sala no encontrada\"}");
                return;
            }
            sendJsonResponse(exchange, 200, buildStateJson(session, false));
        }
    }

    static class StreamHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String code = getParamFromQuery(exchange.getRequestURI().getQuery(), "room").toUpperCase();
            RoomSession session = rooms.get(code);
            if (session == null) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }

            exchange.getResponseHeaders().set("Content-Type", "text/event-stream; charset=UTF-8");
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            exchange.getResponseHeaders().set("Connection", "keep-alive");
            exchange.sendResponseHeaders(200, 0);

            OutputStream os = exchange.getResponseBody();
            session.subscribers.add(os);

            try {
                String initialEvent = "data: " + buildStateJson(session, false) + "\n\n";
                os.write(initialEvent.getBytes(StandardCharsets.UTF_8));
                os.flush();
            } catch (IOException e) {
                session.subscribers.remove(os);
            }

            try {
                while (true) {
                    Thread.sleep(2000);
                    os.write(": ping\n\n".getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }
            } catch (Exception e) {
                session.subscribers.remove(os);
                if (session.subscribers.size() > 0) {
                    broadcastState(session, true);
                } else {
                    rooms.remove(code);
                }
            }
        }
    }

    private static void broadcastState(RoomSession session, boolean disconnected) {
        String eventData = "data: " + buildStateJson(session, disconnected) + "\n\n";
        byte[] bytes = eventData.getBytes(StandardCharsets.UTF_8);

        for (OutputStream os : session.subscribers) {
            try {
                os.write(bytes);
                os.flush();
            } catch (IOException e) {
                session.subscribers.remove(os);
            }
        }
    }

    static class LegalMovesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            String code = getParamFromQuery(query, "room").toUpperCase();
            String fromStr = getParamFromQuery(query, "from");

            RoomSession session = rooms.get(code);
            if (session == null) {
                sendJsonResponse(exchange, 404, "[]");
                return;
            }

            Game game = session.room.getGame();
            try {
                Square from = Square.from(fromStr);
                List<String> legalSquares = new ArrayList<>();
                rulesEngine= new MoveValidator(game.getCurrentTurn(), game.getBoard(), game.getState());
                for (Rank rank : Rank.values()) {
                    for (File file : File.values()) {
                        Square to = new Square(file, rank);
                        Move move = new Move(from, to, game.getCurrentTurn());
                        if (rulesEngine.isValidMove( move)) {
                            legalSquares.add(file.name().toLowerCase() + rank.value());
                        }
                    }
                }

                String json = "[" + String.join(",", legalSquares.stream().map(s -> "\"" + s + "\"").toList()) + "]";
                sendJsonResponse(exchange, 200, json);
            } catch (Exception e) {
                sendJsonResponse(exchange, 400, "[]");
            }
        }
    }

    static class MoveHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            BufferedReader br = new BufferedReader(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) body.append(line);

            String payload = body.toString();
            String code = getParamFromQuery(payload, "room").toUpperCase();
            String playerColorStr = getParamFromQuery(payload, "color");
            String fromStr = getParamFromQuery(payload, "from");
            String toStr = getParamFromQuery(payload, "to");
            String promoStr = getParamFromQuery(payload, "promotion");

            RoomSession session = rooms.get(code);
            if (session == null) {
                sendJsonResponse(exchange, 404, "{\"status\":\"error\",\"message\":\"Sala no encontrada\"}");
                return;
            }

            Game game = session.room.getGame();

            synchronized (session) {
                try {
                    if (!session.blackJoined) {
                        throw new InvalidMoveException("Esperando a que se una el jugador de Negras...");
                    }
                    if (session.gameOver || session.whiteTimeSeconds == 0 || session.blackTimeSeconds == 0) {
                        throw new InvalidMoveException("La partida ha finalizado.");
                    }

                    Color playerColor = Color.valueOf(playerColorStr);
                    if (game.getCurrentTurn() != playerColor) {
                        throw new InvalidMoveException("No es tu turno.");
                    }

                    Square from = Square.from(fromStr);
                    Square to = Square.from(toStr);
                    PieceType promotion = (promoStr != null && !promoStr.isEmpty()) ? PieceType.valueOf(promoStr) : null;

                    Move playerMove = new Move(from, to, game.getCurrentTurn(), promotion);
                    game.makeMove(playerMove);
                    session.moveHistory.add(fromStr + " ➔ " + toStr);
                    rulesEngine= new MoveValidator(game.getCurrentTurn(), game.getBoard(), game.getState());
                    if (rulesEngine.isCheckmate( game.getCurrentTurn()) ||
                            drawRule.checkRule(game.getBoard(), null, game.getCurrentTurn(), game.getState())) {
                        session.gameOver = true;
                    }

                    broadcastState(session, false);
                    sendJsonResponse(exchange, 200, buildStateJson(session, false));

                } catch (InvalidMoveException e) {
                    sendJsonResponse(exchange, 400, String.format("{\"status\":\"error\",\"message\":\"%s\"}", e.getMessage()));
                } catch (Exception e) {
                    sendJsonResponse(exchange, 400, String.format("{\"status\":\"error\",\"message\":\"Movimiento inválido: %s\"}", e.getMessage()));
                }
            }
        }
    }

    private static String buildStateJson(RoomSession session, boolean disconnected) {
        Game game = session.room.getGame();
        String fen = serializer.serialize(game.getBoard());
        boolean inCheck = rulesEngine.isInCheck(game.getBoard(), game.getCurrentTurn(), game.getState());
        boolean checkmate = rulesEngine.isCheckmate(game.getBoard(), game.getCurrentTurn(), game.getState()) || session.whiteTimeSeconds == 0 || session.blackTimeSeconds == 0;
        boolean isDraw = drawRule.checkRule(game.getBoard(), null, game.getCurrentTurn(), game.getState());

        String capturedJson = getCapturedPiecesJson(game.getBoard());
        String historyJson = "[" + String.join(",", session.moveHistory.stream().map(m -> "\"" + m + "\"").toList()) + "]";

        return String.format(
                "{\"status\":\"ok\",\"roomCode\":\"%s\",\"fen\":\"%s\",\"turn\":\"%s\",\"inCheck\":%b,\"checkmate\":%b,\"draw\":%b,\"blackJoined\":%b,\"disconnected\":%b,\"whiteTime\":%d,\"blackTime\":%d,\"history\":%s,%s}",
                session.code, fen, game.getCurrentTurn(), inCheck, checkmate, isDraw, session.blackJoined, disconnected, session.whiteTimeSeconds, session.blackTimeSeconds, historyJson, capturedJson
        );
    }

    private static String getCapturedPiecesJson(Board board) {
        Map<PieceType, Integer> initial = Map.of(
                PieceType.PAWN, 8, PieceType.ROOK, 2, PieceType.KNIGHT, 2, PieceType.BISHOP, 2, PieceType.QUEEN, 1
        );

        Map<PieceType, Integer> currentWhite = new HashMap<>();
        Map<PieceType, Integer> currentBlack = new HashMap<>();

        for (Piece piece : board.pieces().values()) {
            if (piece.color() == Color.WHITE) {
                currentWhite.put(piece.type(), currentWhite.getOrDefault(piece.type(), 0) + 1);
            } else {
                currentBlack.put(piece.type(), currentBlack.getOrDefault(piece.type(), 0) + 1);
            }
        }

        List<String> capturedByWhite = new ArrayList<>();
        List<String> capturedByBlack = new ArrayList<>();

        for (var entry : initial.entrySet()) {
            int missingBlack = entry.getValue() - currentBlack.getOrDefault(entry.getKey(), 0);
            for (int i = 0; i < missingBlack; i++) capturedByWhite.add("\"" + entry.getKey().name() + "\"");

            int missingWhite = entry.getValue() - currentWhite.getOrDefault(entry.getKey(), 0);
            for (int i = 0; i < missingWhite; i++) capturedByBlack.add("\"" + entry.getKey().name() + "\"");
        }

        return String.format("\"capturedByWhite\":[%s],\"capturedByBlack\":[%s]",
                String.join(",", capturedByWhite),
                String.join(",", capturedByBlack));
    }

    private static String getParamFromQuery(String query, String param) {
        if (query == null) return "";
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=");
            if (kv.length == 2 && kv[0].equals(param)) return kv[1];
        }
        return "";
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] response = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, response.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    private static String getHtmlContent() {
        return """
            <!DOCTYPE html>
            <html lang="es">
            <head>
                <meta charset="UTF-8">
                <title>ULPGC Chess - Multijugador</title>
                <link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap">
                <style>
                    :root {
                        --bg-main: #161512;
                        --panel-bg: #262421;
                        --panel-dark: #1e1d1a;
                        --accent-green: #81b64c;
                        --accent-blue: #38bdf8;
                        --text-light: #eaebd0;
                        --text-muted: #989795;
                        --sq-light: #eeeed2;
                        --sq-dark: #769656;
                        --selected-sq: rgba(255, 255, 51, 0.75);
                        --danger: #eb5757;
                    }

                    body.theme-blue { --sq-light: #dee3e6; --sq-dark: #8ca2ad; }
                    body.theme-wood { --sq-light: #f0d9b5; --sq-dark: #b58863; }
                    body.theme-dark { --sq-light: #4b5563; --sq-dark: #1f2937; }

                    body {
                        font-family: 'Inter', system-ui, sans-serif;
                        background-color: var(--bg-main);
                        color: var(--text-light);
                        display: flex;
                        justify-content: center;
                        align-items: center;
                        min-height: 100vh;
                        margin: 0;
                        overflow-x: hidden;
                    }

                    #lobby-screen {
                        background-color: var(--panel-bg);
                        padding: 30px;
                        border-radius: 12px;
                        width: 360px;
                        text-align: center;
                        box-shadow: 0 20px 40px rgba(0,0,0,0.6);
                        border: 1px solid rgba(255,255,255,0.06);
                    }

                    #lobby-screen h1 { margin: 0 0 6px 0; font-size: 1.6rem; }
                    #lobby-screen p { color: var(--text-muted); font-size: 0.85rem; margin-bottom: 22px; }

                    .lobby-section { display: flex; flex-direction: column; gap: 10px; margin-bottom: 20px; }

                    .divider {
                        display: flex;
                        align-items: center;
                        color: var(--text-muted);
                        font-size: 0.75rem;
                        margin: 14px 0;
                    }
                    .divider::before, .divider::after { content: ''; flex: 1; border-bottom: 1px solid #3c3935; }
                    .divider span { padding: 0 8px; }

                    .join-row { display: flex; gap: 8px; }

                    input[type="text"] {
                        flex: 1;
                        background: var(--panel-dark);
                        border: 1px solid #3c3935;
                        border-radius: 6px;
                        padding: 10px;
                        color: white;
                        font-size: 1rem;
                        font-weight: 700;
                        text-align: center;
                        letter-spacing: 2px;
                        text-transform: uppercase;
                    }
                    input[type="text"]:focus { outline: none; border-color: var(--accent-green); }

                    #game-screen {
                        display: none;
                        gap: 20px;
                        align-items: center;
                        transform: scale(0.92);
                        transform-origin: center;
                    }

                    .board-column { display: flex; flex-direction: column; gap: 8px; }

                    .player-card {
                        display: flex;
                        justify-content: space-between;
                        align-items: center;
                        background-color: var(--panel-bg);
                        padding: 8px 12px;
                        border-radius: 6px;
                        width: 416px;
                        box-sizing: border-box;
                    }

                    .player-info { display: flex; align-items: center; gap: 10px; }
                    .avatar {
                        width: 30px; height: 30px;
                        background: #3c3935; border-radius: 4px;
                        display: flex; align-items: center; justify-content: center;
                        font-size: 16px;
                    }

                    .player-name { font-weight: 600; font-size: 0.85rem; }
                    
                    .player-timer {
                        font-family: monospace;
                        font-size: 0.95rem;
                        font-weight: 700;
                        background: var(--panel-dark);
                        padding: 4px 8px;
                        border-radius: 4px;
                        color: var(--text-light);
                    }
                    .player-timer.active-timer {
                        background: var(--accent-green);
                        color: #000;
                    }

                    .captured-mini { font-size: 16px; letter-spacing: -2px; }

                    .board-frame {
                        display: grid;
                        grid-template-columns: repeat(8, 52px);
                        grid-template-rows: repeat(8, 52px);
                        border-radius: 4px;
                        overflow: hidden;
                        box-shadow: 0 10px 25px rgba(0,0,0,0.6);
                    }

                    .square {
                        width: 52px; height: 52px;
                        display: flex; align-items: center; justify-content: center;
                        cursor: pointer; user-select: none; position: relative;
                    }

                    .white-sq { background-color: var(--sq-light); }
                    .black-sq { background-color: var(--sq-dark); }

                    .piece { font-size: 38px; line-height: 1; z-index: 2; pointer-events: none; }
                    .piece.white-piece { color: #ffffff; filter: drop-shadow(0 2px 3px rgba(0,0,0,0.85)); }
                    .piece.black-piece { color: #1a1a1a; filter: drop-shadow(0 2px 3px rgba(255,255,255,0.2)); }

                    .square.selected { background-color: var(--selected-sq) !important; }
                    .square.legal::after { content: ''; position: absolute; width: 16px; height: 16px; background-color: rgba(0,0,0,0.25); border-radius: 50%; pointer-events: none; }
                    .square.legal-capture { box-shadow: inset 0 0 0 4px rgba(235, 87, 87, 0.75); }

                    .sidebar {
                        background-color: var(--panel-bg);
                        width: 280px; height: 456px;
                        border-radius: 8px; display: flex; flex-direction: column;
                        justify-content: space-between; padding: 15px;
                        box-shadow: 0 10px 25px rgba(0,0,0,0.5);
                    }

                    .room-badge {
                        background: var(--panel-dark);
                        border: 1px dashed var(--accent-green);
                        padding: 8px;
                        border-radius: 6px;
                        display: flex;
                        justify-content: space-between;
                        align-items: center;
                        margin-bottom: 10px;
                    }

                    .room-code-text {
                        font-family: monospace;
                        font-size: 1.1rem;
                        font-weight: 800;
                        color: var(--accent-green);
                        letter-spacing: 2px;
                    }

                    #status-banner { font-size: 0.82rem; color: var(--text-muted); font-weight: 500; margin-bottom: 10px; }

                    .history-box {
                        background-color: var(--panel-dark); flex-grow: 1;
                        border-radius: 6px; padding: 10px; overflow-y: auto;
                        font-family: monospace; font-size: 0.82rem; color: #d1d5db; margin-bottom: 12px;
                    }

                    .control-panel { display: flex; flex-direction: column; gap: 8px; }
                    .btn {
                        background-color: var(--accent-green); color: white;
                        border: none; padding: 10px 14px; border-radius: 6px;
                        font-weight: 600; font-size: 0.88rem; cursor: pointer; text-align: center;
                    }
                    .btn-secondary { background-color: #3c3935; }
                    .btn:hover { filter: brightness(1.1); }

                    .theme-selector { display: flex; gap: 6px; justify-content: space-between; }
                    .theme-btn { flex: 1; padding: 5px; background: #3c3935; border: none; border-radius: 4px; color: var(--text-light); font-size: 0.75rem; cursor: pointer; }

                    #log, #lobby-log { color: var(--danger); font-size: 0.8rem; min-height: 16px; font-weight: 500; text-align: center; }

                    #promo-modal { display: none; position: fixed; top: 0; left: 0; width: 100%; height: 100%; background: rgba(0,0,0,0.75); backdrop-filter: blur(4px); justify-content: center; align-items: center; z-index: 100; }
                    .promo-content { background: var(--panel-bg); padding: 20px; border-radius: 8px; text-align: center; }
                    .promo-buttons { display: flex; gap: 10px; margin-top: 12px; }
                    .promo-btn { font-size: 32px; background: var(--panel-dark); border: 1px solid rgba(255,255,255,0.1); border-radius: 6px; width: 55px; height: 55px; cursor: pointer; color: var(--text-light); }
                </style>
            </head>
            <body class="theme-wood">

                <!-- LOBBY -->
                <div id="lobby-screen">
                    <h1>♟️ ULPGC Chess</h1>
                    <p>Multijugador con temporizador fluido</p>

                    <div class="lobby-section">
                        <button class="btn" onclick="createRoom()">Crear Sala Multijugador</button>
                    </div>

                    <div class="divider"><span>O ÚNETE CON CÓDIGO</span></div>

                    <div class="join-row">
                        <input type="text" id="join-code-input" maxlength="4" placeholder="CÓDIGO">
                        <button class="btn" onclick="joinRoom()">Entrar</button>
                    </div>
                    <div id="lobby-log" style="margin-top:10px;"></div>
                </div>

                <!-- JUEGO -->
                <div id="game-screen">
                    <div class="board-column">
                        <div class="player-card">
                            <div class="player-info">
                                <div class="avatar" id="top-avatar">♟️</div>
                                <span class="player-name" id="top-player-name">Oponente</span>
                            </div>
                            <div style="display:flex; align-items:center; gap:10px;">
                                <div id="top-captured" class="captured-mini"></div>
                                <div class="player-timer" id="top-timer">05:00</div>
                            </div>
                        </div>

                        <div id="board" class="board-frame"></div>

                        <div class="player-card">
                            <div class="player-info">
                                <div class="avatar" id="bottom-avatar">👑</div>
                                <span class="player-name" id="bottom-player-name">Tú</span>
                            </div>
                            <div style="display:flex; align-items:center; gap:10px;">
                                <div id="bottom-captured" class="captured-mini"></div>
                                <div class="player-timer" id="bottom-timer">05:00</div>
                            </div>
                        </div>
                    </div>

                    <div class="sidebar">
                        <div>
                            <div class="room-badge" id="room-badge-box">
                                <div>
                                    <div style="font-size:0.65rem; color:var(--text-muted); text-transform:uppercase;">Código Sala</div>
                                    <div class="room-code-text" id="display-room-code">----</div>
                                </div>
                                <button class="theme-btn" style="flex:none; padding:6px 10px;" onclick="copyRoomCode()">Copiar</button>
                            </div>
                            <div id="status-banner">Conectando...</div>
                        </div>

                        <div class="history-box" id="history-box">
                            <div style="color: var(--text-muted); text-align: center; margin-top: 30px;">Historial vacío</div>
                        </div>

                        <div id="log"></div>

                        <div class="control-panel">
                            <button class="btn btn-secondary" onclick="location.reload()">Salir al Lobby</button>
                            <div class="theme-selector">
                                <button class="theme-btn" onclick="setTheme('wood')">Clásico</button>
                                <button class="theme-btn" onclick="setTheme('blue')">Azulado</button>
                                <button class="theme-btn" onclick="setTheme('dark')">Oscuro</button>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- MODAL PROMOCIÓN -->
                <div id="promo-modal">
                    <div class="promo-content">
                        <h3 style="margin-top:0; color:var(--text-light); font-size:1rem;">Elige coronación</h3>
                        <div class="promo-buttons">
                            <button class="promo-btn" onclick="selectPromotion('QUEEN')">♕</button>
                            <button class="promo-btn" onclick="selectPromotion('ROOK')">♖</button>
                            <button class="promo-btn" onclick="selectPromotion('BISHOP')">♗</button>
                            <button class="promo-btn" onclick="selectPromotion('KNIGHT')">♘</button>
                        </div>
                    </div>
                </div>

                <script>
                    const pieceSymbolsWhite = { 'PAWN': '♙', 'ROOK': '♖', 'KNIGHT': '♘', 'BISHOP': '♗', 'QUEEN': '♕' };
                    const pieceSymbolsBlack = { 'PAWN': '♟', 'ROOK': '♜', 'KNIGHT': '♞', 'BISHOP': '♝', 'QUEEN': '♛' };
                    const pieceSymbols = {
                        'P': '♙', 'R': '♖', 'N': '♘', 'B': '♗', 'Q': '♕', 'K': '♔',
                        'p': '♟', 'r': '♜', 'n': '♞', 'b': '♝', 'q': '♛', 'k': '♚'
                    };
                    const files = ['a','b','c','d','e','f','g','h'];

                    let roomCode = null;
                    let myColor = 'WHITE';
                    let selectedSquare = null;
                    let legalMoves = [];
                    let pendingMove = null;
                    let currentGameData = null;
                    let eventSource = null;
                    let lastFen = '';

                    let whiteTime = 300;
                    let blackTime = 300;
                    let clockInterval = null;

                    function setTheme(themeName) { document.body.className = 'theme-' + themeName; }

                    function formatTime(totalSeconds) {
                        const mins = Math.floor(totalSeconds / 60);
                        const secs = totalSeconds % 60;
                        return String(mins).padStart(2, '0') + ':' + String(secs).padStart(2, '0');
                    }

                    function copyRoomCode() {
                        navigator.clipboard.writeText(roomCode);
                        document.getElementById('log').style.color = 'var(--accent-green)';
                        document.getElementById('log').innerText = '¡Copiado!';
                        setTimeout(() => { document.getElementById('log').innerText = ''; }, 2000);
                    }

                    async function createRoom() {
                        const res = await fetch(`/api/create-room`);
                        const data = await res.json();
                        if (data.status === 'ok') {
                            enterGame(data.roomCode, data.playerColor);
                        }
                    }

                    async function joinRoom() {
                        const inputVal = document.getElementById('join-code-input').value.trim().toUpperCase();
                        if (!inputVal) {
                            document.getElementById('lobby-log').innerText = 'Introduce un código.';
                            return;
                        }
                        const res = await fetch(`/api/join-room?code=${inputVal}`);
                        const data = await res.json();
                        if (data.status === 'ok') {
                            enterGame(data.roomCode, data.playerColor);
                        } else {
                            document.getElementById('lobby-log').innerText = data.message;
                        }
                    }

                    function enterGame(code, color) {
                        roomCode = code;
                        myColor = color;

                        document.getElementById('lobby-screen').style.display = 'none';
                        document.getElementById('game-screen').style.display = 'flex';
                        document.getElementById('display-room-code').innerText = roomCode;

                        if (myColor === 'WHITE') {
                            document.getElementById('top-player-name').innerText = 'Oponente (Negras)';
                            document.getElementById('bottom-player-name').innerText = 'Tú (Blancas)';
                        } else {
                            document.getElementById('top-player-name').innerText = 'Oponente (Blancas)';
                            document.getElementById('bottom-player-name').innerText = 'Tú (Negras)';
                        }

                        if (clockInterval) clearInterval(clockInterval);
                        clockInterval = setInterval(() => {
                            if (currentGameData && currentGameData.blackJoined && !currentGameData.checkmate && !currentGameData.draw) {
                                if (currentGameData.turn === 'WHITE' && whiteTime > 0) {
                                    whiteTime--;
                                } else if (currentGameData.turn === 'BLACK' && blackTime > 0) {
                                    blackTime--;
                                }
                                updateTimersUI();
                            }
                        }, 1000);

                        eventSource = new EventSource(`/api/stream?room=${roomCode}`);
                        eventSource.onmessage = (event) => {
                            const data = JSON.parse(event.data);
                            currentGameData = data;

                            whiteTime = data.whiteTime;
                            blackTime = data.blackTime;

                            if (data.disconnected) {
                                const banner = document.getElementById('status-banner');
                                banner.innerHTML = `<b style="color:var(--danger)">⚠️ ¡El oponente se ha desconectado!</b>`;
                                return;
                            }

                            updateTimersUI();
                            updateStatus(data);
                            renderCapturedPieces(data.capturedByWhite, data.capturedByBlack);
                            renderHistory(data.history);

                            if (data.fen !== lastFen) {
                                lastFen = data.fen;
                                selectedSquare = null;
                                legalMoves = [];
                                renderBoard(data.fen);
                            }
                        };
                    }

                    function updateTimersUI() {
                        const topTimer = document.getElementById('top-timer');
                        const bottomTimer = document.getElementById('bottom-timer');
                        if (!currentGameData) return;

                        let whiteStr = formatTime(whiteTime);
                        let blackStr = formatTime(blackTime);
                        let turn = currentGameData.turn;

                        if (myColor === 'WHITE') {
                            bottomTimer.innerText = whiteStr;
                            topTimer.innerText = blackStr;
                            bottomTimer.className = 'player-timer' + (turn === 'WHITE' ? ' active-timer' : '');
                            topTimer.className = 'player-timer' + (turn === 'BLACK' ? ' active-timer' : '');
                        } else {
                            bottomTimer.innerText = blackStr;
                            topTimer.innerText = whiteStr;
                            bottomTimer.className = 'player-timer' + (turn === 'BLACK' ? ' active-timer' : '');
                            topTimer.className = 'player-timer' + (turn === 'WHITE' ? ' active-timer' : '');
                        }
                    }

                    function updateStatus(data) {
                        const banner = document.getElementById('status-banner');
                        if (!data.blackJoined) {
                            banner.innerHTML = `<span style="color:var(--accent-blue)">⏳ Esperando rival... Código: <b>${roomCode}</b></span>`;
                            return;
                        }

                        if (data.checkmate) {
                            const winner = data.turn === 'WHITE' ? 'Negras (♚)' : 'Blancas (♔)';
                            banner.innerHTML = `<b style="color:var(--danger)">¡Partida Finalizada! Ganan ${winner}</b>`;
                        } else if (data.draw) {
                            banner.innerHTML = `<b style="color:var(--text-light)">¡Tablas en la partida!</b>`;
                        } else if (data.inCheck) {
                            const turnName = data.turn === 'WHITE' ? 'Blancas (♔)' : 'Negras (♚)';
                            banner.innerHTML = `<b style="color:var(--danger)">⚠️ ¡${turnName} en Jaque!</b>`;
                        } else {
                            const isMyTurn = data.turn === myColor;
                            const turnName = data.turn === 'WHITE' ? 'Blancas (♔)' : 'Negras (♚)';
                            banner.innerHTML = isMyTurn
                                ? `<b style="color:var(--accent-green)">🟢 Tu turno (${turnName})</b>`
                                : `Turno del rival (${turnName})`;
                        }
                    }

                    function renderCapturedPieces(byWhite, byBlack) {
                        const topCap = document.getElementById('top-captured');
                        const bottomCap = document.getElementById('bottom-captured');
                        topCap.innerHTML = '';
                        bottomCap.innerHTML = '';

                        const whiteList = byWhite.map(p => `<span style="color:#111">${pieceSymbolsBlack[p] || ''}</span>`).join('');
                        const blackList = byBlack.map(p => `<span style="color:#fff">${pieceSymbolsWhite[p] || ''}</span>`).join('');

                        if (myColor === 'WHITE') {
                            bottomCap.innerHTML = whiteList;
                            topCap.innerHTML = blackList;
                        } else {
                            bottomCap.innerHTML = blackList;
                            topCap.innerHTML = whiteList;
                        }
                    }

                    function renderHistory(history) {
                        if (!history || history.length === 0) return;
                        const historyBox = document.getElementById('history-box');
                        historyBox.innerHTML = history.map((m, idx) => `<div>${idx + 1}. ${m}</div>`).join('');
                        historyBox.scrollTop = historyBox.scrollHeight;
                    }

                    function renderBoard(fen) {
                        const boardDiv = document.getElementById('board');
                        boardDiv.innerHTML = '';
                        const rows = fen.split(' ')[0].split('/');

                        let matrix = Array.from({ length: 8 }, () => Array(8).fill(''));
                        for (let r = 0; r < 8; r++) {
                            let col = 0;
                            for (let char of rows[r]) {
                                if (!isNaN(char)) {
                                    col += parseInt(char);
                                } else {
                                    matrix[r][col] = char;
                                    col++;
                                }
                            }
                        }

                        const rowOrder = myColor === 'WHITE' ? [0,1,2,3,4,5,6,7] : [7,6,5,4,3,2,1,0];
                        const colOrder = myColor === 'WHITE' ? [0,1,2,3,4,5,6,7] : [7,6,5,4,3,2,1,0];

                        for (let r of rowOrder) {
                            let rankNum = 8 - r;
                            for (let c of colOrder) {
                                let coord = files[c] + rankNum;
                                createSquare(boardDiv, coord, matrix[r][c], (r + c) % 2 === 0);
                            }
                        }
                    }

                    function createSquare(container, coord, pieceChar, isLight) {
                        const div = document.createElement('div');
                        div.className = `square ${isLight ? 'white-sq' : 'black-sq'}`;
                        div.dataset.coord = coord;

                        if (pieceChar !== '') {
                            const pieceSpan = document.createElement('span');
                            const isWhite = pieceChar === pieceChar.toUpperCase();
                            pieceSpan.className = `piece ${isWhite ? 'white-piece' : 'black-piece'}`;
                            pieceSpan.innerText = pieceSymbols[pieceChar] || '';
                            div.appendChild(pieceSpan);
                        }

                        if (selectedSquare === coord) div.classList.add('selected');

                        if (legalMoves.includes(coord)) {
                            div.classList.add(pieceChar !== '' ? 'legal-capture' : 'legal');
                        }

                        div.onclick = () => handleSquareClick(coord, pieceChar);
                        container.appendChild(div);
                    }

                    async function handleSquareClick(coord, pieceChar) {
                        const logEl = document.getElementById('log');
                        logEl.style.color = 'var(--danger)';
                        logEl.innerText = '';

                        if (!currentGameData || !currentGameData.blackJoined) {
                            logEl.innerText = 'Espera a que se una el oponente.';
                            return;
                        }

                        if (currentGameData.turn !== myColor) {
                            logEl.innerText = 'Es el turno de tu oponente.';
                            return;
                        }

                        const isMyPiece = pieceChar !== '' && (
                            (myColor === 'WHITE' && pieceChar === pieceChar.toUpperCase()) ||
                            (myColor === 'BLACK' && pieceChar === pieceChar.toLowerCase())
                        );

                        if (!selectedSquare) {
                            if (isMyPiece) {
                                selectedSquare = coord;
                                await fetchLegalMoves(coord);
                                renderBoard(currentGameData.fen);
                            }
                        } else {
                            if (selectedSquare === coord) {
                                selectedSquare = null;
                                legalMoves = [];
                                renderBoard(currentGameData.fen);
                            } else if (legalMoves.includes(coord)) {
                                const toRank = parseInt(coord[1]);
                                const sourceSquare = document.querySelector(`[data-coord='${selectedSquare}'] .piece`);
                                const isWhitePawn = sourceSquare && sourceSquare.classList.contains('white-piece') && sourceSquare.innerText === '♙';
                                const isBlackPawn = sourceSquare && sourceSquare.classList.contains('black-piece') && sourceSquare.innerText === '♟';
                                const isPromotion = (isWhitePawn && toRank === 8) || (isBlackPawn && toRank === 1);

                                if (isPromotion) {
                                    pendingMove = { from: selectedSquare, to: coord };
                                    document.getElementById('promo-modal').style.display = 'flex';
                                } else {
                                    await sendMove(selectedSquare, coord, '');
                                }
                                selectedSquare = null;
                                legalMoves = [];
                            } else if (isMyPiece) {
                                selectedSquare = coord;
                                legalMoves = [];
                                await fetchLegalMoves(coord);
                                renderBoard(currentGameData.fen);
                            } else {
                                selectedSquare = null;
                                legalMoves = [];
                                renderBoard(currentGameData.fen);
                            }
                        }
                    }

                    async function fetchLegalMoves(coord) {
                        try {
                            const res = await fetch(`/api/legal-moves?room=${roomCode}&from=${coord}`);
                            legalMoves = await res.json();
                        } catch (e) {
                            legalMoves = [];
                        }
                    }

                    async function selectPromotion(pieceType) {
                        document.getElementById('promo-modal').style.display = 'none';
                        if (pendingMove) {
                            await sendMove(pendingMove.from, pendingMove.to, pieceType);
                            pendingMove = null;
                        }
                    }

                    async function sendMove(from, to, promotion) {
                        let body = `room=${roomCode}&color=${myColor}&from=${from}&to=${to}`;
                        if (promotion) body += `&promotion=${promotion}`;

                        const res = await fetch('/api/move', {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                            body: body
                        });
                        const data = await res.json();

                        if (data.status !== 'ok') {
                            document.getElementById('log').innerText = data.message;
                            renderBoard(currentGameData.fen);
                        }
                    }
                </script>
            </body>
            </html>
            """;
    }
}