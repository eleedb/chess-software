/** Casos de uso del lobby: crear sala, unirse, mirar y ver el histórico de partidas. */
export class RoomService {
    #backend;
    #session;
    #names;
    #pollEvery;
    #timer = null;
    code = null; // sala en la que estamos, o null

    constructor(backend, session, names, pollEvery = 1500) {
        this.#backend = backend;
        this.#session = session;
        this.#names = names;
        this.#pollEvery = pollEvery;
    }

    async open() {
        this.code = (await this.#backend.openRoom()).code;
        return this.code;
    }

    /** Pregunta por la sala hasta que entra el rival (onStart(gameId)), se cierra (onClosed) o algo falla (onError). */
    waitForRival({ onStart, onClosed, onError }) {
        this.#stopWaiting();
        const timer = this.#timer = setInterval(async () => {
            let room, match;
            try {
                room = await this.#backend.room(this.code);
                if (room.matchId) match = await this.#backend.match(room.matchId);
            } catch (e) {
                if (timer === this.#timer) { this.leave(); onError(e); }
                return;
            }
            if (timer !== this.#timer || room.status === 'WAITING') return; // ya no se espera, o aún no hay rival
            this.#stopWaiting();
            if (room.status === 'PLAYING') onStart(match.gameId);
            else { this.leave(); onClosed(); }
        }, this.#pollEvery);
    }

    async cancel() {
        const code = this.code;
        this.leave();
        await this.#backend.finishRoom(code).catch(() => {});
    }

    /** Entra como jugador. Devuelve el id de la partida. */
    async join(text) {
        const code = validCode(text);
        const match = await this.#backend.joinRoom(code);
        this.code = code;
        return match.gameId;
    }

    /** Entra como espectador. Devuelve el id de la partida. */
    async watch(text) {
        const code = validCode(text);
        const room = await this.#backend.room(code);
        if (!room.matchId) throw new Error('La partida de esa sala aún no ha empezado.');
        const match = await this.#backend.match(room.matchId);
        this.code = code;
        return match.gameId;
    }

    /** Deja la sala (y de esperar al rival, si se estaba esperando). */
    leave() {
        this.#stopWaiting();
        this.code = null;
    }

    /** Histórico del usuario, de la más reciente a la más antigua: { gameId, color, rival, createdAt }. */
    async myGames() {
        const me = this.#session.user.userId;
        const matches = [...await this.#backend.matchesOf(me)].sort((a, b) => b.createdAt.localeCompare(a.createdAt));
        return Promise.all(matches.map(async match => {
            const white = match.whitePlayerId === me;
            return {
                gameId: match.gameId,
                color: white ? 'WHITE' : 'BLACK',
                rival: await this.#names.of(white ? match.blackPlayerId : match.whitePlayerId),
                createdAt: match.createdAt
            };
        }));
    }

    #stopWaiting() {
        clearInterval(this.#timer);
        this.#timer = null;
    }
}

function validCode(text) {
    const code = text.trim().toUpperCase();
    if (code.length !== 4) throw new Error('Introduce un código de 4 caracteres.');
    return code;
}
