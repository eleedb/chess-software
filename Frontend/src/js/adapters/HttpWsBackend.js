import { ChessBackend, UnauthorizedError } from '../ports/ChessBackend.js';

/** Adaptador real: API REST con fetch y partida en vivo por WebSocket, a través de nginx (mismo origen). */
export class HttpWsBackend extends ChessBackend {
    #token = null;

    useToken(token) { this.#token = token; }

    login(username, password) { return this.#request('POST', '/api/auth/login', { username, password }); }
    logout() { return this.#request('POST', '/api/auth/logout'); }
    checkSession() { return this.#request('GET', '/api/auth/session'); }
    register(username, email, password) { return this.#request('POST', '/api/users', { username, email, password }); }
    deleteAccount(userId) { return this.#request('DELETE', `/api/users/${encodeURIComponent(userId)}`); }
    requestPasswordReset(email) { return this.#request('POST', '/api/auth/password/forgot', { email }); }
    resetPassword(token, password) { return this.#request('POST', '/api/auth/password/reset', { token, password }); }
    async usernameOf(userId) { return (await this.#request('GET', `/api/users/${encodeURIComponent(userId)}`)).username; }

    openRoom() { return this.#request('POST', '/api/matches/rooms'); }
    room(code) { return this.#request('GET', `/api/matches/rooms/${encodeURIComponent(code)}`); }
    async joinRoom(code) { return (await this.#request('POST', `/api/matches/rooms/${encodeURIComponent(code)}/join`)).match; }
    finishRoom(code) { return this.#request('POST', `/api/matches/rooms/${encodeURIComponent(code)}/finish`); }
    match(matchId) { return this.#request('GET', `/api/matches/${encodeURIComponent(matchId)}`); }
    matchesOf(userId) { return this.#request('GET', `/api/matches?playerId=${encodeURIComponent(userId)}`); }

    connectToGame(gameId, listener) {
        const protocol = location.protocol === 'https:' ? 'wss' : 'ws';
        const socket = new WebSocket(`${protocol}://${location.host}/ws/${encodeURIComponent(gameId)}`);
        const send = message => { if (socket.readyState === WebSocket.OPEN) socket.send(message); };

        socket.onopen = () => send(`AUTH ${this.#token}`); // el token no va en la URL: así no queda en los logs
        socket.onclose = () => listener.onClose();
        socket.onmessage = event => {
            const message = JSON.parse(event.data);
            switch (message.type) {
                case 'joined': return listener.onJoined(message.role);
                case 'state': return listener.onState(message);
                case 'legal': return listener.onLegalMoves(message.to);
                case 'error': return listener.onError(message.message);
            }
        };

        return {
            legalMoves: from => send(`LEGAL ${from}`),
            move: (from, to, promotion) => send(['MOVE', from, to, promotion].filter(Boolean).join(' ')),
            resign: () => send('RESIGN'),
            close: () => { socket.onclose = socket.onmessage = null; socket.close(); }
        };
    }

    async #request(method, path, body) {
        const headers = { 'Content-Type': 'application/json' };
        if (this.#token) headers.Authorization = `Bearer ${this.#token}`;
        const response = await fetch(path, { method, headers, body: body && JSON.stringify(body) });
        const data = await response.json().catch(() => null); // hay respuestas sin cuerpo
        if (response.ok) return data;
        const message = data?.error || `Error ${response.status}`;
        throw response.status === 401 ? new UnauthorizedError(message) : new Error(message);
    }
}
