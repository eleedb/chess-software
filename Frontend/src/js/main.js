import { HttpWsBackend } from './adapters/HttpWsBackend.js';
import { MockBackend } from './adapters/MockBackend.js';
import { LiveGame } from './application/LiveGame.js';
import { PlayerNames } from './application/PlayerNames.js';
import { RoomService } from './application/RoomService.js';
import { SessionService } from './application/SessionService.js';
import { AuthView } from './ui/AuthView.js';
import { GameView } from './ui/GameView.js';
import { LobbyView } from './ui/LobbyView.js';

// Único sitio donde se elige el adaptador: con ?mock la web funciona sin ningún servicio
const mock = new URLSearchParams(location.search).has('mock');
const backend = mock ? new MockBackend() : new HttpWsBackend();

const session = new SessionService(backend, mock ? sessionStorage : localStorage);
const names = new PlayerNames(backend);
const rooms = new RoomService(backend, session, names);
const game = new LiveGame(backend);

const authView = new AuthView(session, { onLogin: () => lobbyView.show() });
const lobbyView = new LobbyView(session, rooms, {
    onEnterGame: gameId => game.enter(gameId, rooms.code, gameView),
    onLogout: message => authView.show(message, true),
    onSessionExpired: () => { session.forget(); authView.show('Tu sesión ha caducado. Vuelve a entrar.'); }
});
const gameView = new GameView(game, names, {
    onExit: message => { game.leave(); rooms.leave(); lobbyView.show(message); }
});

// El token de recuperación va tras '#' para que el navegador nunca lo envíe al servidor (ni a sus logs)
const resetToken = new URLSearchParams(location.hash.slice(1)).get('token');
if (resetToken) authView.showPasswordReset(resetToken);
else if (await session.restore()) lobbyView.show();
else authView.show();
