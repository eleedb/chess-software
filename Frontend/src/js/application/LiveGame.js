import { Position, colorOf } from './Position.js';

/**
 * Casos de uso de la partida en vivo: entrar, elegir casilla, mover, coronar, rendirse y salir.
 * Las reglas las aplica el servidor; aquí solo se guarda lo que se ve y lo que el usuario tiene seleccionado.
 *
 * La vista recibe: onJoined(), onState({ first, newMove }), onSelection(), onPromotion(), onError(mensaje),
 * onRejected(mensaje) si no se ha podido entrar, y onDisconnected().
 */
export class LiveGame {
    #backend;
    #view;
    #connection = null;
    #joined = false;
    #roomClosed = false;
    #promotion = null;
    #syncedAt = 0;

    roomCode = null;
    state = null;      // último estado recibido del servidor
    position = null;
    myColor = 'WHITE';
    spectator = false;
    selected = null;
    legal = [];

    constructor(backend) { this.#backend = backend; }

    enter(gameId, roomCode, view) {
        this.leave();
        this.#view = view;
        this.roomCode = roomCode;
        this.state = this.position = null;
        this.#joined = this.#roomClosed = false;
        this.#clearSelection();
        this.#connection = this.#backend.connectToGame(gameId, {
            onJoined: role => this.#onJoined(role),
            onState: state => this.#onState(state),
            onLegalMoves: squares => { this.legal = squares; view.onSelection(); },
            onError: message => this.#joined ? view.onError(message) : view.onRejected(message),
            onClose: () => { if (this.#joined) view.onDisconnected(); }
        });
    }

    selectSquare(square) {
        if (!this.isMyTurn) return;
        if (this.selected && this.legal.includes(square)) return this.#moveTo(square);
        const piece = this.position.pieceAt(square);
        this.#clearSelection();
        if (piece && colorOf(piece) === this.myColor) {
            this.selected = square;
            this.#connection.legalMoves(square);
        }
        this.#view.onSelection();
    }

    /** @param piece Q, R, B o N */
    promote(piece) {
        if (!this.#promotion) return;
        this.#connection.move(this.#promotion.from, this.#promotion.to, piece);
        this.#promotion = null;
    }

    resign() { this.#connection.resign(); }

    leave() {
        this.#connection?.close();
        this.#connection = null;
    }

    get isRunning() { return Boolean(this.state?.started && !this.state.over); }
    get isMyTurn() { return this.isRunning && !this.spectator && this.state.turn === this.myColor; }
    get rivalColor() { return this.myColor === 'WHITE' ? 'BLACK' : 'WHITE'; }

    /** Segundos que le quedan a un color, descontando lo que ha pasado desde el último mensaje del servidor. */
    secondsLeft(color) {
        const seconds = color === 'WHITE' ? this.state.whiteTime : this.state.blackTime;
        const ticking = this.isRunning && this.state.turn === color;
        return Math.max(0, seconds - (ticking ? (Date.now() - this.#syncedAt) / 1000 : 0));
    }

    #onJoined(role) {
        this.#joined = true;
        this.spectator = role === 'SPECTATOR';
        this.myColor = this.spectator ? 'WHITE' : role; // el espectador ve el tablero desde las blancas
        this.#view.onJoined();
    }

    #onState(state) {
        const first = this.state === null;
        const newMove = !first && state.history.length > this.state.history.length;
        this.state = state;
        this.position = new Position(state.fen);
        this.#syncedAt = Date.now();
        this.#clearSelection();
        this.#closeRoomIfOver();
        this.#view.onState({ first, newMove });
    }

    /** Tarea accesoria: si falla, la partida sigue en pantalla. */
    #closeRoomIfOver() {
        if (!this.state.over || this.spectator || !this.roomCode || this.#roomClosed) return;
        this.#roomClosed = true;
        this.#backend.finishRoom(this.roomCode).catch(() => {});
    }

    #moveTo(to) {
        const from = this.selected;
        const promotes = this.position.pieceAt(from).toLowerCase() === 'p' && (to[1] === '8' || to[1] === '1');
        if (promotes) {
            this.#promotion = { from, to };
            this.#view.onPromotion();
        } else this.#connection.move(from, to);
    }

    #clearSelection() {
        this.selected = null;
        this.legal = [];
        this.#promotion = null;
    }
}
