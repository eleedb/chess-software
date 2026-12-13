import { ChessBackend } from '../ports/ChessBackend.js';

const ME = 'yo', RIVAL = 'rival';
const PIECE_NAMES = { k: 'KING', q: 'QUEEN', r: 'ROOK', b: 'BISHOP', n: 'KNIGHT', p: 'PAWN' };
const SQUARES = [8, 7, 6, 5, 4, 3, 2, 1].flatMap(rank => [...'abcdefgh'].map(file => file + rank));
const colorOf = piece => piece === piece.toUpperCase() ? 'WHITE' : 'BLACK';
const opposite = color => color === 'WHITE' ? 'BLACK' : 'WHITE';

/**
 * Adaptador de mentira: todo en memoria, sin red ni servicios. Sirve para enseñar y probar el frontend solo.
 * Acepta cualquier usuario y un rival automático contesta moviendo peones. NO aplica las reglas del ajedrez
 * (son cosa de GameService): deja mover a cualquier casilla sin pieza propia y gana quien come el rey.
 */
export class MockBackend extends ChessBackend {
    #username = 'Invitado';
    #rooms = new Map();
    #matches = new Map();
    #rivalDelay;

    constructor(rivalDelay = 600) {
        super();
        this.#rivalDelay = rivalDelay;
    }

    useToken() {}

    async login(username) {
        this.#username = username;
        return { token: 'token-de-prueba', userId: ME, username };
    }
    async logout() {}
    async checkSession() {}
    async register() {}
    async deleteAccount() {}
    async requestPasswordReset() {}
    async resetPassword() {}
    async usernameOf(userId) { return userId === ME ? this.#username : 'Rival de prueba'; }

    async openRoom() {
        const room = { code: 'MOCK', status: 'WAITING', matchId: null };
        this.#rooms.set(room.code, room);
        return { ...room };
    }

    /** El rival se une a la sala la primera vez que se pregunta por ella. */
    async room(code) {
        const room = this.#rooms.get(code);
        if (!room) throw new Error('Sala no encontrada');
        if (room.status === 'WAITING') Object.assign(room, { status: 'PLAYING', matchId: this.#newMatch(ME, RIVAL).id });
        return { ...room };
    }

    async joinRoom(code) {
        const match = this.#newMatch(RIVAL, ME);
        this.#rooms.set(code, { code, status: 'PLAYING', matchId: match.id });
        return match;
    }

    async finishRoom(code) {
        const room = this.#rooms.get(code);
        if (room) room.status = 'FINISHED';
    }

    async match(matchId) { return this.#matches.get(matchId); }
    async matchesOf() { return [...this.#matches.values()]; }

    connectToGame(gameId, listener) {
        const match = [...this.#matches.values()].find(m => m.gameId === gameId);
        const myColor = match.whitePlayerId === ME ? 'WHITE' : 'BLACK';
        const game = new MockGame(match);
        let open = true;
        const later = (action, delay = 0) => setTimeout(() => { if (open) action(); }, delay);
        const publish = () => listener.onState(game.state());
        const rivalTurn = () => later(() => {
            if (game.over || game.turn === myColor) return;
            game.playAnyPawn();
            publish();
        }, this.#rivalDelay);

        later(() => { listener.onJoined(myColor); publish(); rivalTurn(); });
        return {
            legalMoves: from => later(() => listener.onLegalMoves(game.targets(from))),
            move: (from, to, promotion) => later(() => { game.move(from, to, promotion); publish(); rivalTurn(); }),
            resign: () => later(() => { game.end('RESIGNED', opposite(myColor)); publish(); }),
            close: () => { open = false; }
        };
    }

    #newMatch(whitePlayerId, blackPlayerId) {
        const id = `match-${this.#matches.size + 1}`;
        const match = { id, whitePlayerId, blackPlayerId, gameId: `game-${id}`, createdAt: new Date().toISOString() };
        this.#matches.set(id, match);
        return match;
    }
}

/** Tablero en memoria que genera los mismos mensajes "state" que GameService. */
class MockGame {
    turn = 'WHITE';
    over = false;
    #match;
    #pieces = new Map([...'rnbqkbnrpppppppp'].map((piece, i) => [SQUARES[i], piece])
        .concat([...'PPPPPPPPRNBQKBNR'].map((piece, i) => [SQUARES[48 + i], piece])));
    #moves = [];
    #captured = { WHITE: [], BLACK: [] };
    #lastCapture = null;
    #status = 'ONGOING';
    #winner = null;

    constructor(match) { this.#match = match; }

    targets(from) {
        const piece = this.#pieces.get(from);
        return SQUARES.filter(to => !this.#pieces.has(to) || colorOf(this.#pieces.get(to)) !== colorOf(piece));
    }

    move(from, to, promotion = '') {
        const piece = this.#pieces.get(from), target = this.#pieces.get(to);
        this.#lastCapture = target ? { square: to, piece: PIECE_NAMES[target.toLowerCase()], color: colorOf(target) } : null;
        if (target) this.#captured[this.turn].push(this.#lastCapture.piece);
        this.#pieces.delete(from);
        this.#pieces.set(to, !promotion ? piece : this.turn === 'WHITE' ? promotion : promotion.toLowerCase());
        this.#moves.push(from + to + promotion.toLowerCase());
        if (this.#lastCapture?.piece === 'KING') this.end('CHECKMATE', this.turn);
        this.turn = opposite(this.turn);
    }

    /** Avanza una casilla el primer peón que pueda; si no queda ninguno, se rinde. */
    playAnyPawn() {
        const pawn = this.turn === 'WHITE' ? 'P' : 'p', step = this.turn === 'WHITE' ? 1 : -1;
        for (const [from, piece] of this.#pieces) {
            const to = from[0] + (Number(from[1]) + step);
            if (piece === pawn && SQUARES.includes(to) && !this.#pieces.has(to))
                return this.move(from, to, '18'.includes(to[1]) ? 'Q' : '');
        }
        this.end('RESIGNED', opposite(this.turn));
    }

    end(status, winner) {
        this.over = true;
        this.#status = status;
        this.#winner = winner;
    }

    state() {
        const last = this.#moves.at(-1);
        return {
            whitePlayerId: this.#match.whitePlayerId, blackPlayerId: this.#match.blackPlayerId,
            fen: this.#fen(), turn: this.turn, started: true, over: this.over, status: this.#status, winner: this.#winner,
            inCheck: false, whiteTime: 300, blackTime: 300, history: [...this.#moves],
            capturedByWhite: [...this.#captured.WHITE], capturedByBlack: [...this.#captured.BLACK],
            lastCapture: this.#lastCapture, lastMove: last && { from: last.slice(0, 2), to: last.slice(2, 4) }
        };
    }

    #fen() {
        const all = SQUARES.map(square => this.#pieces.get(square) ?? '1').join('');
        return all.match(/.{8}/g).join('/').replace(/1+/g, empty => empty.length);
    }
}
