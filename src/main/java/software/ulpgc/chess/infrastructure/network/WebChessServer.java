package software.ulpgc.chess.infrastructure.network;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import software.ulpgc.chess.architecture.domain.model.File;
import software.ulpgc.chess.infrastructure.adapters.FenBoardSerializer;
import software.ulpgc.chess.architecture.domain.model.*;
import software.ulpgc.chess.architecture.domain.exception.InvalidMoveException;
import software.ulpgc.chess.architecture.domain.service.rules.ChessRulesEngine;
import software.ulpgc.chess.architecture.domain.service.rules.DrawRule;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class WebChessServer {

    private static final int PORT = 8080;
    private static Game game;
    private static final FenBoardSerializer serializer = new FenBoardSerializer();
    private static final ChessRulesEngine rulesEngine = new ChessRulesEngine();
    private static final DrawRule drawRule = new DrawRule(rulesEngine);

    public static void main(String[] args) throws IOException {
        Room room = new Room("room-1", "WEB1", "JugadorBlancas");
        room.joinPlayer("JugadorNegras");
        game = room.getGame();

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/board", new BoardHandler());
        server.createContext("/api/move", new MoveHandler());
        server.createContext("/api/legal-moves", new LegalMovesHandler());

        server.setExecutor(null);
        server.start();

        System.out.println("==================================================");
        System.out.println("🟢 SERVIDOR WEB DE AJEDREZ INICIADO CON ÉXITO");
        System.out.println("👉 Abre tu navegador e ingresa a: http://localhost:" + PORT);
        System.out.println("==================================================");
    }

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String html = getHtmlContent();
            byte[] response = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        }
    }

    static class BoardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String fen = serializer.serialize(game.getBoard());
            boolean inCheck = rulesEngine.isInCheck(game.getBoard(), game.getCurrentTurn(), game.getState());
            boolean checkmate = rulesEngine.isCheckmate(game.getBoard(), game.getCurrentTurn(), game.getState());
            boolean isDraw = drawRule.checkRule(game.getBoard(), null, game.getCurrentTurn(), game.getState());

            String json = String.format("{\"fen\":\"%s\",\"turn\":\"%s\",\"inCheck\":%b,\"checkmate\":%b,\"draw\":%b}",
                    fen, game.getCurrentTurn(), inCheck, checkmate, isDraw);
            sendJsonResponse(exchange, 200, json);
        }
    }

    static class LegalMovesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getQuery();
            String fromStr = getParamFromQuery(query, "from");
            try {
                Square from = Square.from(fromStr);
                List<String> legalSquares = new ArrayList<>();

                for (Rank rank : Rank.values()) {
                    for (File file : File.values()) {
                        Square to = new Square(file, rank);
                        Move move = new Move(from, to, game.getCurrentTurn());
                        if (rulesEngine.isValidMove(game.getBoard(), move, game.getCurrentTurn(), game.getState())) {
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

        private String getParamFromQuery(String query, String param) {
            if (query == null) return "";
            for (String pair : query.split("&")) {
                String[] kv = pair.split("=");
                if (kv.length == 2 && kv[0].equals(param)) return kv[1];
            }
            return "";
        }
    }

    static class MoveHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8);
            BufferedReader br = new BufferedReader(isr);
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) body.append(line);

            String payload = body.toString();
            String fromStr = getParam(payload, "from");
            String toStr = getParam(payload, "to");
            String promoStr = getParam(payload, "promotion");

            try {
                Square from = Square.from(fromStr);
                Square to = Square.from(toStr);
                PieceType promotion = (promoStr != null && !promoStr.isEmpty()) ? PieceType.valueOf(promoStr) : null;

                Move move = new Move(from, to, game.getCurrentTurn(), promotion);
                game.makeMove(move);

                String fen = serializer.serialize(game.getBoard());
                boolean inCheck = rulesEngine.isInCheck(game.getBoard(), game.getCurrentTurn(), game.getState());
                boolean checkmate = rulesEngine.isCheckmate(game.getBoard(), game.getCurrentTurn(), game.getState());
                boolean isDraw = drawRule.checkRule(game.getBoard(), null, game.getCurrentTurn(), game.getState());

                String jsonResponse = String.format("{\"status\":\"ok\",\"fen\":\"%s\",\"turn\":\"%s\",\"inCheck\":%b,\"checkmate\":%b,\"draw\":%b}",
                        fen, game.getCurrentTurn(), inCheck, checkmate, isDraw);
                sendJsonResponse(exchange, 200, jsonResponse);

            } catch (InvalidMoveException e) {
                String errorJson = String.format("{\"status\":\"error\",\"message\":\"%s\"}", e.getMessage());
                sendJsonResponse(exchange, 400, errorJson);
            } catch (Exception e) {
                String errorJson = String.format("{\"status\":\"error\",\"message\":\"Movimiento inválido: %s\"}", e.getMessage());
                sendJsonResponse(exchange, 400, errorJson);
            }
        }

        private String getParam(String payload, String param) {
            for (String pair : payload.split("&")) {
                String[] kv = pair.split("=");
                if (kv.length == 2 && kv[0].equals(param)) return kv[1];
            }
            return "";
        }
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
                <title>Ajedrez ULPGC - Premium Edition</title>
                <style>
                    :root {
                        --bg-main: #0f172a;
                        --panel-bg: #1e293b;
                        --accent: #38bdf8;
                        --sq-selected: #facc15;
                        --danger: #ef4444;
                        --success: #22c55e;
                        --text-main: #f8fafc;
                    }

                    body {
                        font-family: 'Inter', system-ui, -apple-system, sans-serif;
                        background: var(--bg-main);
                        color: var(--text-main);
                        display: flex;
                        flex-direction: column;
                        align-items: center;
                        justify-content: center;
                        min-height: 100vh;
                        margin: 0;
                    }

                    .container {
                        display: flex;
                        flex-direction: column;
                        align-items: center;
                        background: var(--panel-bg);
                        padding: 30px;
                        border-radius: 16px;
                        box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.5), 0 10px 10px -5px rgba(0, 0, 0, 0.4);
                        border: 1px solid rgba(255, 255, 255, 0.05);
                    }

                    h1 {
                        margin: 0 0 10px 0;
                        color: var(--accent);
                        font-size: 1.8rem;
                        letter-spacing: 1px;
                    }

                    #status-banner {
                        padding: 8px 16px;
                        border-radius: 8px;
                        font-weight: 600;
                        margin-bottom: 20px;
                        font-size: 0.95rem;
                        background: #334155;
                        color: #94a3b8;
                        transition: all 0.3s ease;
                        text-align: center;
                        min-width: 250px;
                    }

                    #status-banner.check {
                        background: rgba(239, 68, 68, 0.2);
                        color: #fca5a5;
                        border: 1px solid var(--danger);
                    }

                    #status-banner.win {
                        background: rgba(34, 197, 94, 0.2);
                        color: #86efac;
                        border: 1px solid var(--success);
                    }

                    .board-frame {
                        display: grid;
                        grid-template-columns: repeat(8, 70px);
                        grid-template-rows: repeat(8, 70px);
                        border: 5px solid #0f172a;
                        border-radius: 8px;
                        overflow: hidden;
                        box-shadow: 0 10px 20px rgba(0,0,0,0.4);
                    }

                    .square {
                        width: 70px;
                        height: 70px;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        font-size: 46px;
                        cursor: pointer;
                        user-select: none;
                        position: relative;
                        transition: background-color 0.1s ease;
                    }

                    .white-sq { background-color: #f1f5f9; color: #0f172a; }
                    .black-sq { background-color: #475569; color: #f8fafc; }

                    .square.selected {
                        background-color: var(--sq-selected) !important;
                    }

                    .square.legal::after {
                        content: '';
                        position: absolute;
                        width: 22px;
                        height: 22px;
                        background-color: rgba(14, 165, 233, 0.7);
                        border-radius: 50%;
                        box-shadow: 0 0 8px var(--accent);
                    }

                    .square.legal-capture {
                        box-shadow: inset 0 0 0 4px var(--danger);
                    }

                    .square:hover {
                        filter: brightness(1.1);
                    }

                    #log {
                        margin-top: 15px;
                        color: var(--danger);
                        font-weight: 500;
                        height: 20px;
                        font-size: 0.9rem;
                    }

                    /* Modal de Promoción */
                    #promo-modal {
                        display: none;
                        position: fixed;
                        top: 0; left: 0; width: 100%; height: 100%;
                        background: rgba(15, 23, 42, 0.8);
                        backdrop-filter: blur(4px);
                        justify-content: center;
                        align-items: center;
                        z-index: 100;
                    }
                    .promo-content {
                        background: var(--panel-bg);
                        padding: 30px;
                        border-radius: 14px;
                        text-align: center;
                        border: 1px solid var(--accent);
                        box-shadow: 0 20px 25px -5px rgba(0,0,0,0.5);
                    }
                    .promo-buttons {
                        display: flex;
                        gap: 15px;
                        margin-top: 20px;
                        justify-content: center;
                    }
                    .promo-btn {
                        font-size: 40px;
                        background: #334155;
                        border: 2px solid transparent;
                        border-radius: 10px;
                        width: 70px; height: 70px;
                        cursor: pointer;
                        color: var(--text-main);
                        transition: all 0.2s;
                    }
                    .promo-btn:hover {
                        background: var(--accent);
                        border-color: #fff;
                        transform: translateY(-3px);
                    }
                </style>
            </head>
            <body>
                <div class="container">
                    <h1>Ajedrez ULPGC</h1>
                    <div id="status-banner">Cargando partida...</div>
                    <div id="board" class="board-frame"></div>
                    <div id="log"></div>
                </div>

                <!-- Ventana emergente de Promoción -->
                <div id="promo-modal">
                    <div class="promo-content">
                        <h3 style="margin-top: 0; color: var(--accent);">Elige pieza de coronación</h3>
                        <div class="promo-buttons">
                            <button class="promo-btn" onclick="selectPromotion('QUEEN')">♕</button>
                            <button class="promo-btn" onclick="selectPromotion('ROOK')">♖</button>
                            <button class="promo-btn" onclick="selectPromotion('BISHOP')">♗</button>
                            <button class="promo-btn" onclick="selectPromotion('KNIGHT')">♘</button>
                        </div>
                    </div>
                </div>

                <script>
                    const pieceSymbols = {
                        'P': '♙', 'R': '♖', 'N': '♘', 'B': '♗', 'Q': '♕', 'K': '♔',
                        'p': '♟', 'r': '♜', 'n': '♞', 'b': '♝', 'q': '♛', 'k': '♚'
                    };
                    const files = ['a','b','c','d','e','f','g','h'];
                    let selectedSquare = null;
                    let legalMoves = [];
                    let pendingMove = null;
                    let currentFenData = null;

                    async function fetchBoard() {
                        const res = await fetch('/api/board');
                        const data = await res.json();
                        currentFenData = data;
                        renderBoard(data.fen);
                        updateStatus(data);
                    }

                    function updateStatus(data) {
                        const banner = document.getElementById('status-banner');
                        banner.className = '';
                        
                        if (data.checkmate) {
                            banner.classList.add('win');
                            const winner = data.turn === 'WHITE' ? 'Negras (♚)' : 'Blancas (♔)';
                            banner.innerText = `¡Jaque Mate! Ganan las ${winner}`;
                        } else if (data.draw) {
                            banner.classList.add('win');
                            banner.innerText = `¡Tablas / Empate en la partida!`;
                        } else if (data.inCheck) {
                            banner.classList.add('check');
                            const turnName = data.turn === 'WHITE' ? 'Blancas (♔)' : 'Negras (♚)';
                            banner.innerText = `⚠️ ¡${turnName} está en Jaque!`;
                        } else {
                            const turnName = data.turn === 'WHITE' ? 'Blancas (♔)' : 'Negras (♚)';
                            banner.innerText = `Turno actual: ${turnName}`;
                        }
                    }

                    function renderBoard(fen) {
                        const boardDiv = document.getElementById('board');
                        boardDiv.innerHTML = '';
                        const rows = fen.split(' ')[0].split('/');

                        for (let r = 0; r < 8; r++) {
                            let rankNum = 8 - r;
                            let col = 0;
                            for (let char of rows[r]) {
                                if (!isNaN(char)) {
                                    let count = parseInt(char);
                                    for (let i = 0; i < count; i++) {
                                        createSquare(boardDiv, files[col] + rankNum, '', (r + col) % 2 === 0);
                                        col++;
                                    }
                                } else {
                                    createSquare(boardDiv, files[col] + rankNum, pieceSymbols[char] || '', (r + col) % 2 === 0);
                                    col++;
                                }
                            }
                        }
                    }

                    function createSquare(container, coord, pieceChar, isLight) {
                        const div = document.createElement('div');
                        div.className = `square ${isLight ? 'white-sq' : 'black-sq'}`;
                        div.innerText = pieceChar;
                        div.dataset.coord = coord;

                        if (selectedSquare === coord) {
                            div.classList.add('selected');
                        }

                        if (legalMoves.includes(coord)) {
                            if (pieceChar !== '') {
                                div.classList.add('legal-capture');
                            } else {
                                div.classList.add('legal');
                            }
                        }

                        div.onclick = () => handleSquareClick(coord, pieceChar);
                        container.appendChild(div);
                    }

                    async function handleSquareClick(coord, pieceChar) {
                        document.getElementById('log').innerText = '';
                        
                        if (!selectedSquare) {
                            if (pieceChar !== '') {
                                selectedSquare = coord;
                                await fetchLegalMoves(coord);
                                renderBoard(currentFenData.fen);
                            }
                        } else {
                            if (selectedSquare === coord) {
                                selectedSquare = null;
                                legalMoves = [];
                                renderBoard(currentFenData.fen);
                            } else if (legalMoves.includes(coord)) {
                                const fromRank = parseInt(selectedSquare[1]);
                                const toRank = parseInt(coord[1]);
                                
                                const sourceElem = document.querySelector(`[data-coord='${selectedSquare}']`);
                                const isPawn = sourceElem && (sourceElem.innerText === '♙' || sourceElem.innerText === '♟');
                                const isPromotionRank = (toRank === 8 && coord[1] === '8') || (toRank === 1 && coord[1] === '1');

                                if (isPawn && isPromotionRank) {
                                    pendingMove = { from: selectedSquare, to: coord };
                                    document.getElementById('promo-modal').style.display = 'flex';
                                } else {
                                    await sendMove(selectedSquare, coord, '');
                                }
                                selectedSquare = null;
                                legalMoves = [];
                            } else {
                                selectedSquare = coord;
                                legalMoves = [];
                                await fetchLegalMoves(coord);
                                renderBoard(currentFenData.fen);
                            }
                        }
                    }

                    async function fetchLegalMoves(coord) {
                        try {
                            const res = await fetch(`/api/legal-moves?from=${coord}`);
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
                        let body = `from=${from}&to=${to}`;
                        if (promotion) {
                            body += `&promotion=${promotion}`;
                        }

                        const res = await fetch('/api/move', {
                            method: 'POST',
                            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                            body: body
                        });
                        const data = await res.json();
                        currentFenData = data;
                        
                        if (data.status === 'ok') {
                            renderBoard(data.fen);
                            updateStatus(data);
                        } else {
                            document.getElementById('log').innerText = data.message;
                            renderBoard(data.fen);
                        }
                    }

                    fetchBoard();
                </script>
            </body>
            </html>
            """;
    }
}