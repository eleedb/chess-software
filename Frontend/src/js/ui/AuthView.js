import { $, showMessage, showScreen } from './dom.js';

/** Pantalla de acceso: entrar, crear cuenta y recuperar la contraseña. */
export class AuthView {
    #session;
    #resetToken = null;

    constructor(session, { onLogin }) {
        this.#session = session;
        for (const button of document.querySelectorAll('#auth [data-tab]'))
            button.onclick = () => this.#showTab(button.dataset.tab);

        this.#onSubmit('tab-login', async () => {
            await session.login($('login-user').value.trim(), $('login-pass').value);
            $('login-pass').value = '';
            onLogin();
        });
        this.#onSubmit('tab-register', async () => {
            await session.register($('reg-user').value.trim(), $('reg-email').value.trim(), $('reg-pass').value);
            $('reg-pass').value = '';
            onLogin();
        });
        this.#onSubmit('tab-forgot', async () => {
            await session.requestPasswordReset($('forgot-email').value.trim());
            showMessage('auth-msg', 'Si el email está registrado, recibirás un enlace para cambiar la contraseña.', true);
        });
        this.#onSubmit('tab-reset', () => this.#resetPassword());
    }

    show(message, ok) {
        showScreen('auth');
        this.#showTab('login');
        showMessage('auth-msg', message, ok);
    }

    showPasswordReset(resetToken) {
        this.#resetToken = resetToken;
        showScreen('auth');
        this.#showTab('reset');
    }

    async #resetPassword() {
        await this.#session.resetPassword(this.#resetToken, $('reset-pass').value);
        history.replaceState(null, '', location.pathname + location.search); // quita el token de la barra de direcciones
        this.show('Contraseña cambiada. Ya puedes entrar.', true);
    }

    #showTab(tab) {
        for (const form of document.querySelectorAll('#auth form'))
            form.style.display = form.id === `tab-${tab}` ? 'flex' : 'none';
        $('auth-tabs').style.display = tab === 'reset' ? 'none' : 'flex';
        for (const button of $('auth-tabs').children) button.classList.toggle('on', button.dataset.tab === tab);
        showMessage('auth-msg');
    }

    #onSubmit(formId, action) {
        $(formId).onsubmit = async event => {
            event.preventDefault();
            try { await action(); } catch (e) { showMessage('auth-msg', e.message); }
        };
    }
}
