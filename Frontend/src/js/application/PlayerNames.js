/** Nombres de los usuarios, recordando los que ya se han pedido. */
export class PlayerNames {
    #backend;
    #names = new Map();

    constructor(backend) { this.#backend = backend; }

    async of(userId) {
        if (!this.#names.has(userId))
            this.#names.set(userId, await this.#backend.usernameOf(userId).catch(() => 'cuenta eliminada'));
        return this.#names.get(userId);
    }
}
