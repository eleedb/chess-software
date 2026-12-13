import { UnauthorizedError } from '../ports/ChessBackend.js';
import { $, COLOR_NAMES, escapeHtml, showMessage, showScreen } from './dom.js';

/** Lobby: crear sala, unirse o mirar con un código, histórico de partidas y cuenta. */
export class LobbyView {
    #session;
    #rooms;
    #navigation;

    /** @param navigation { onEnterGame(gameId), onLogout(mensaje), onSessionExpired() } */
    constructor(session, rooms, navigation) {
        this.#session = session;
        this.#rooms = rooms;
        this.#navigation = navigation;

        const join = () => this.#try(async () => navigation.onEnterGame(await rooms.join($('code-input').value)));
        const watch = () => this.#try(async () => navigation.onEnterGame(await rooms.watch($('code-input').value)));
        $('join-room').onclick = join;
        $('code-input').onkeydown = event => { if (event.key === 'Enter') join(); };
        $('watch-room').onclick = watch;
        $('open-room').onclick = () => this.#try(() => this.#openRoom());
        $('cancel-room').onclick = async () => { await rooms.cancel(); this.show(); };
        $('logout').onclick = async () => { rooms.leave(); await session.logout(); navigation.onLogout(); };
        $('delete-account').onclick = () => this.#try(() => this.#deleteAccount());
    }

    show(message) {
        showScreen('lobby');
        $('me-name').textContent = this.#session.user.username;
        this.#showWaiting(false);
        showMessage('lobby-msg', message);
        this.#showMyGames();
    }

    async #openRoom() {
        $('waiting-code').textContent = await this.#rooms.open();
        this.#showWaiting(true);
        showMessage('lobby-msg');
        this.#rooms.waitForRival({
            onStart: gameId => this.#navigation.onEnterGame(gameId),
            onClosed: () => this.show(),
            onError: e => this.show(e.message)
        });
    }

    async #deleteAccount() {
        if (!confirm('¿Seguro que quieres borrar tu cuenta? Tus partidas jugadas se conservarán.')) return;
        await this.#session.deleteAccount();
        this.#navigation.onLogout('Tu cuenta se ha eliminado.');
    }

    async #showMyGames() {
        const box = $('my-games');
        try {
            const games = await this.#rooms.myGames();
            if (games.length) box.replaceChildren(...games.map(game => this.#gameRow(game)));
            else box.innerHTML = '<small style="color:var(--muted)">Aún no has jugado ninguna partida.</small>';
        } catch (e) {
            box.innerHTML = `<small style="color:var(--red)">${escapeHtml(e.message)}</small>`;
        }
    }

    #gameRow({ gameId, rival, color, createdAt }) {
        const row = document.createElement('div');
        const date = new Date(createdAt).toLocaleDateString();
        row.innerHTML = `<span>vs <b>${escapeHtml(rival)}</b> · ${COLOR_NAMES[color]} · ${date}</span><button class="link">Abrir</button>`;
        row.querySelector('button').onclick = () => this.#navigation.onEnterGame(gameId);
        return row;
    }

    #showWaiting(waiting) {
        $('lobby-main').style.display = waiting ? 'none' : 'block';
        $('waiting').style.display = waiting ? 'block' : 'none';
    }

    async #try(action) {
        try {
            await action();
        } catch (e) {
            if (e instanceof UnauthorizedError) this.#navigation.onSessionExpired();
            else showMessage('lobby-msg', e.message);
        }
    }
}
