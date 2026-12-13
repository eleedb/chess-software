import { BoardView } from './BoardView.js';
import { $, COLOR_NAMES, showScreen } from './dom.js';
import { animateCapture, playSound } from './effects.js';
import { cssColor, glyph, sortByValue, totalValue } from './pieces.js';

const END_REASONS = {
    CHECKMATE: 'Jaque mate', TIMEOUT: 'Tiempo agotado', RESIGNED: 'Rendición', ABANDONED: 'Un jugador se desconectó',
    STALEMATE: 'Rey ahogado', INSUFFICIENT_MATERIAL: 'Material insuficiente',
    FIFTY_MOVE_RULE: 'Regla de los 50 movimientos', THREEFOLD_REPETITION: 'Triple repetición'
};

const colored = (color, text) => `<span style="color:var(--${color})">${text}</span>`;

/** Pantalla de la partida: tablero, relojes, capturas, jugadas y avisos. Escucha los eventos de LiveGame. */
export class GameView {
    #game;
    #names;
    #board;
    #onExit;

    /** @param onExit(mensaje) se llama al salir de la partida o si no se ha podido entrar */
    constructor(game, names, { onExit }) {
        this.#game = game;
        this.#names = names;
        this.#board = new BoardView(game);
        this.#onExit = onExit;

        $('resign').onclick = () => game.resign();
        $('leave-game').onclick = () => onExit();
        $('copy-btn').onclick = () => { navigator.clipboard.writeText(game.roomCode); this.#toast('¡Código copiado!'); };
        for (const button of document.querySelectorAll('[data-theme]'))
            button.onclick = () => { document.body.className = button.dataset.theme; };
        for (const button of document.querySelectorAll('[data-piece]'))
            button.onclick = () => { $('promo').style.display = 'none'; game.promote(button.dataset.piece); };
        setInterval(() => this.#renderClocks(), 250);
    }

    onJoined() {
        const { roomCode } = this.#game;
        showScreen('game');
        $('code-label').textContent = roomCode ? 'SALA' : 'PARTIDA';
        $('room-code').textContent = roomCode || '—';
        $('copy-btn').style.display = roomCode ? 'block' : 'none';
    }

    onState({ first, newMove }) {
        const { state, myColor } = this.#game;
        $('promo').style.display = 'none';
        this.#board.render();
        this.#renderBanner();
        this.#renderCaptures();
        this.#renderHistory();
        this.#renderClocks();
        if (first) this.#renderNames();
        if (newMove && state.lastCapture)
            animateCapture(state.lastCapture, $(state.lastCapture.color === myColor ? 'top-caps' : 'bottom-caps'));
        else if (newMove) playSound(330, 60);
    }

    onSelection() { this.#board.render(); }
    onPromotion() { $('promo').style.display = 'grid'; }
    onError(message) { this.#toast(message); }
    onRejected(message) { this.#onExit(message); }
    onDisconnected() { this.#toast('Conexión perdida'); }

    async #renderNames() {
        const { state, myColor, rivalColor, spectator } = this.#game;
        const label = async color => {
            const name = await this.#names.of(color === 'WHITE' ? state.whitePlayerId : state.blackPlayerId);
            return `${name} (${COLOR_NAMES[color]})` + (!spectator && color === myColor ? ' · Tú' : '');
        };
        $('bottom-name').textContent = await label(myColor);
        $('top-name').textContent = await label(rivalColor);
    }

    #renderBanner() {
        $('banner').innerHTML = this.#bannerHtml();
        $('resign').style.display = this.#game.isRunning && !this.#game.spectator ? 'block' : 'none';
    }

    #bannerHtml() {
        const { state, spectator, myColor, isMyTurn } = this.#game;
        if (state.over) {
            const reason = END_REASONS[state.status] || state.status;
            if (!state.winner) return `Tablas · ${reason}`;
            if (spectator) return `🏆 Ganan las ${COLOR_NAMES[state.winner]} · ${reason}`;
            return `${state.winner === myColor ? colored('green', '🏆 ¡Ganas!') : colored('red', 'Pierdes')} · ${reason}`;
        }
        if (!state.started)
            return colored('blue', spectator ? '⏳ Esperando a los jugadores…' : '⏳ Esperando a que se conecte el rival…');
        const check = state.inCheck ? colored('red', '⚠️ ¡Jaque!') + ' ' : '';
        if (spectator) return `${check}👁 Espectador · Juegan las ${COLOR_NAMES[state.turn]}`;
        return check + (isMyTurn ? colored('green', '🟢 Tu turno') : 'Turno del rival');
    }

    #renderCaptures() {
        const { state, myColor, rivalColor } = this.#game;
        const capturedBy = color => color === 'WHITE' ? state.capturedByWhite : state.capturedByBlack;
        const mine = capturedBy(myColor), theirs = capturedBy(rivalColor);
        const advantage = totalValue(mine) - totalValue(theirs);
        const tray = (names, color, extra) =>
            sortByValue(names).map(name => `<span class="cp ${cssColor(color)}">${glyph(name)}</span>`).join('')
            + (extra > 0 ? `<span class="adv">+${extra}</span>` : '');
        $('bottom-caps').innerHTML = tray(mine, rivalColor, advantage);
        $('top-caps').innerHTML = tray(theirs, myColor, -advantage);
    }

    #renderHistory() {
        const moves = this.#game.state.history, box = $('history');
        box.innerHTML = '';
        for (let i = 0; i < moves.length; i += 2)
            box.insertAdjacentHTML('beforeend',
                `<div><span class="n">${i / 2 + 1}.</span><span>${moves[i]}</span><span>${moves[i + 1] || ''}</span></div>`);
        box.scrollTop = box.scrollHeight;
    }

    #renderClocks() {
        const { state, myColor, rivalColor, isRunning } = this.#game;
        if (!state) return;
        const twoDigits = n => String(n).padStart(2, '0');
        for (const [id, color] of [['bottom-clock', myColor], ['top-clock', rivalColor]]) {
            const seconds = Math.ceil(this.#game.secondsLeft(color)), active = isRunning && state.turn === color;
            $(id).textContent = `${twoDigits(Math.floor(seconds / 60))}:${twoDigits(seconds % 60)}`;
            $(id).classList.toggle('active', active);
            $(id).classList.toggle('low', active && seconds <= 30);
        }
    }

    #toast(message) {
        $('toast').textContent = message;
        setTimeout(() => { $('toast').textContent = ''; }, 3000);
    }
}
