/** La sesión no es válida (o el usuario y la contraseña no coinciden). */
export class UnauthorizedError extends Error {}

const notImplemented = name => { throw new Error(`ChessBackend.${name}() sin implementar`); };

/**
 * Puerto de salida del frontend: todo lo que la aplicación necesita del servidor.
 * La UI y los casos de uso solo conocen esta clase; cómo viajan los datos lo decide cada adaptador
 * (HttpWsBackend, MockBackend). Todos los métodos son asíncronos salvo useToken y connectToGame,
 * y fallan con un Error cuyo mensaje se puede enseñar al usuario.
 */
export class ChessBackend {
    /** Token con el que se identifican las siguientes llamadas (null para ninguno). */
    useToken(token) { notImplemented('useToken'); }

    // Cuenta y sesión
    async login(username, password) { notImplemented('login'); }          // { token, userId, username }
    async logout() { notImplemented('logout'); }
    async checkSession() { notImplemented('checkSession'); }              // UnauthorizedError si no es válida
    async register(username, email, password) { notImplemented('register'); }
    async deleteAccount(userId) { notImplemented('deleteAccount'); }
    async requestPasswordReset(email) { notImplemented('requestPasswordReset'); }
    async resetPassword(resetToken, password) { notImplemented('resetPassword'); }
    async usernameOf(userId) { notImplemented('usernameOf'); }

    // Salas y partidas. Match: { id, whitePlayerId, blackPlayerId, gameId, createdAt }
    async openRoom() { notImplemented('openRoom'); }                      // Room: { code, status, matchId }
    async room(code) { notImplemented('room'); }
    async joinRoom(code) { notImplemented('joinRoom'); }                  // Match
    async finishRoom(code) { notImplemented('finishRoom'); }
    async match(matchId) { notImplemented('match'); }
    async matchesOf(userId) { notImplemented('matchesOf'); }              // Match[]

    /**
     * Entra en una partida en vivo.
     * @param listener { onJoined(role), onState(state), onLegalMoves(squares), onError(message), onClose() }
     * @returns conexión { legalMoves(from), move(from, to, promotion), resign(), close() }
     */
    connectToGame(gameId, listener) { notImplemented('connectToGame'); }
}
