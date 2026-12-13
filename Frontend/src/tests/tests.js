// Prueba los casos de uso con MockBackend: sin red, sin servicios y sin la UI.
import { HttpWsBackend } from '../js/adapters/HttpWsBackend.js';
import { MockBackend } from '../js/adapters/MockBackend.js';
import { LiveGame } from '../js/application/LiveGame.js';
import { PlayerNames } from '../js/application/PlayerNames.js';
import { Position } from '../js/application/Position.js';
import { RoomService } from '../js/application/RoomService.js';
import { SessionService } from '../js/application/SessionService.js';
import { ChessBackend, UnauthorizedError } from '../js/ports/ChessBackend.js';

const tests = {
    'los dos adaptadores implementan todo el puerto': async () => {
        const port = Object.getOwnPropertyNames(ChessBackend.prototype);
        for (const adapter of [HttpWsBackend, MockBackend])
            equal(port.filter(method => !Object.hasOwn(adapter.prototype, method)), []);
    },
    'la sesión se recuerda y se borra al salir': async () => {
        const { backend, storage, session } = await loggedIn();
        const reloaded = new SessionService(backend, storage);
        equal(await reloaded.restore(), true);
        equal(reloaded.user.username, 'ana');
        await session.logout();
        equal(await new SessionService(backend, storage).restore(), false);
    },
    'una sesión caducada se olvida': async () => {
        const { backend, storage } = await loggedIn();
        backend.checkSession = async () => { throw new UnauthorizedError('caducada'); };
        equal(await new SessionService(backend, storage).restore(), false);
        equal(storage.getItem('session'), null);
    },
    'el código de sala debe tener 4 caracteres': async () => {
        const { rooms } = await loggedIn();
        equal(await errorOf(rooms.join('abc')), 'Introduce un código de 4 caracteres.');
    },
    'el histórico muestra rival y color': async () => {
        const { rooms } = await loggedIn();
        await rooms.join('abcd');
        equal(rooms.code, 'ABCD');
        const [game] = await rooms.myGames();
        equal([game.rival, game.color], ['Rival de prueba', 'BLACK']);
    },
    'se lee la posición de un FEN': async () => {
        const position = new Position('4k3/8/8/8/4P3/8/8/4K3');
        equal([position.pieceAt('e4'), position.pieceAt('a1'), position.kingSquare('BLACK')], ['P', null, 'e8']);
    },
    'crear sala, entrar y mover; el rival contesta': async () => {
        const { game, view } = await playing();
        equal([game.myColor, game.isMyTurn], ['WHITE', true]);
        await select(game, view, 'e2');
        const answer = view.next('onState', () => game.state.history.length === 2);
        game.selectSquare('e4');
        await answer;
        equal([game.state.history[0], game.position.pieceAt('e4')], ['e2e4', 'P']);
    },
    'al llegar a la última fila se pide la pieza de la coronación': async () => {
        const { game, view } = await playing();
        await select(game, view, 'a2');
        const asked = view.next('onPromotion'), moved = view.next('onState');
        game.selectSquare('a8');
        await asked;
        game.promote('N');
        await moved;
        equal([game.state.history[0], game.position.pieceAt('a8')], ['a2a8n', 'N']);
    },
    'al rendirse pierde y se cierra la sala': async () => {
        const { backend, game, view, rooms } = await playing();
        const over = view.next('onState', () => game.state.over);
        game.resign();
        await over;
        equal([game.state.winner, (await backend.room(rooms.code)).status], ['BLACK', 'FINISHED']);
    }
};

// ---------- Ayudas ----------
function equal(actual, expected) {
    const [a, e] = [JSON.stringify(actual), JSON.stringify(expected)];
    if (a !== e) throw new Error(`esperaba ${e} y llegó ${a}`);
}

const errorOf = promise => promise.then(() => 'no ha fallado', e => e.message);

async function loggedIn() {
    const data = new Map();
    const storage = { getItem: k => data.get(k) ?? null, setItem: (k, v) => data.set(k, v), removeItem: k => data.delete(k) };
    const backend = new MockBackend(0), session = new SessionService(backend, storage);
    await session.login('ana', 'clave1234');
    return { backend, storage, session, rooms: new RoomService(backend, session, new PlayerNames(backend), 5) };
}

/** Vista falsa: next(evento, condición) espera a que LiveGame lance ese evento. */
function fakeView() {
    const events = new EventTarget(), view = {};
    for (const name of ['onJoined', 'onState', 'onSelection', 'onPromotion', 'onError', 'onRejected', 'onDisconnected'])
        view[name] = () => events.dispatchEvent(new Event(name));
    view.next = (name, when = () => true) => new Promise((resolve, reject) => {
        events.addEventListener(name, () => { if (when()) resolve(); });
        setTimeout(() => reject(new Error(`no llegó ${name}`)), 2000);
    });
    return view;
}

async function playing() {
    const { backend, rooms } = await loggedIn();
    const game = new LiveGame(backend), view = fakeView();
    await rooms.open();
    const gameId = await new Promise((onStart, onError) => rooms.waitForRival({ onStart, onError, onClosed: onError }));
    const started = view.next('onState');
    game.enter(gameId, rooms.code, view);
    await started;
    return { backend, game, view, rooms };
}

async function select(game, view, square) {
    const legal = view.next('onSelection', () => game.legal.length > 0);
    game.selectSquare(square);
    await legal;
}

// ---------- Ejecución ----------
let failed = 0;
for (const [name, test] of Object.entries(tests)) {
    const item = document.createElement('li');
    try {
        await test();
        item.textContent = `OK · ${name}`;
    } catch (e) {
        failed++;
        item.textContent = `FALLA · ${name}: ${e.message}`;
        item.style.color = 'red';
    }
    document.getElementById('results').appendChild(item);
}
document.getElementById('summary').textContent = `${Object.keys(tests).length - failed} correctos, ${failed} fallidos`;
