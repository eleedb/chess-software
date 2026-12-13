import { UnauthorizedError } from '../ports/ChessBackend.js';

const KEY = 'session';

/** Casos de uso de la cuenta: entrar, crear cuenta, recuperar la contraseña, salir y darse de baja. */
export class SessionService {
    #backend;
    #storage;
    user = null; // { token, userId, username }

    /** @param storage dónde se recuerda la sesión entre recargas (localStorage o algo con su misma interfaz) */
    constructor(backend, storage) {
        this.#backend = backend;
        this.#storage = storage;
    }

    async login(username, password) {
        const { token, userId, username: name } = await this.#backend.login(username, password);
        this.#use({ token, userId, username: name });
        this.#storage.setItem(KEY, JSON.stringify(this.user));
    }

    async register(username, email, password) {
        await this.#backend.register(username, email, password);
        await this.login(username, password);
    }

    /** Recupera la sesión guardada. Devuelve false si no hay o ya no sirve. */
    async restore() {
        const saved = this.#storage.getItem(KEY);
        if (!saved) return false;
        try {
            this.#use(JSON.parse(saved));
            await this.#backend.checkSession();
            return true;
        } catch (e) {
            if (e instanceof UnauthorizedError) this.forget();
            else this.#use(null);
            return false;
        }
    }

    async logout() {
        await this.#backend.logout().catch(() => {}); // aunque falle el servidor, aquí se cierra
        this.forget();
    }

    async deleteAccount() {
        await this.#backend.deleteAccount(this.user.userId);
        this.forget();
    }

    requestPasswordReset(email) { return this.#backend.requestPasswordReset(email); }

    resetPassword(resetToken, password) { return this.#backend.resetPassword(resetToken, password); }

    forget() {
        this.#use(null);
        this.#storage.removeItem(KEY);
    }

    #use(user) {
        this.user = user;
        this.#backend.useToken(user?.token ?? null);
    }
}
