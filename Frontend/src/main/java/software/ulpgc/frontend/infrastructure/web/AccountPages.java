package software.ulpgc.frontend.infrastructure.web;

import software.ulpgc.frontend.infrastructure.web.Html.Message;

/** Páginas de acceso: entrar, crear cuenta y recuperar la contraseña. */
final class AccountPages {
    private AccountPages() {
    }

    static String login(String theme, Message message) {
        return card(theme, message, """
                <div class="tabs"><a class="on" href="/login">Entrar</a><a href="/register">Crear cuenta</a></div>
                <form class="stack" method="post" action="/login">
                    <input name="username" placeholder="Usuario o email" autocomplete="username" required autofocus>
                    <input name="password" type="password" placeholder="Contraseña" autocomplete="current-password" required>
                    <button>Entrar</button>
                    <a href="/forgot">¿Has olvidado tu contraseña?</a>
                </form>""");
    }

    static String register(String theme, Message message) {
        return card(theme, message, """
                <div class="tabs"><a href="/login">Entrar</a><a class="on" href="/register">Crear cuenta</a></div>
                <form class="stack" method="post" action="/register">
                    <input name="username" placeholder="Nombre de usuario (3-20 letras, números o _)" autocomplete="username" required autofocus>
                    <input name="email" type="email" placeholder="Email" autocomplete="email" required>
                    <input name="password" type="password" placeholder="Contraseña (8+ caracteres, letras y números)" autocomplete="new-password" required>
                    <button>Crear cuenta</button>
                    <small>Con tu cuenta puedes ver partidas como espectador. Te conviertes en jugador al jugar tu primera partida.</small>
                </form>""");
    }

    static String forgot(String theme, Message message) {
        return card(theme, message, """
                <form class="stack" method="post" action="/forgot">
                    <p class="sub">Te enviaremos un código para elegir una contraseña nueva.</p>
                    <input name="email" type="email" placeholder="Email de tu cuenta" required autofocus>
                    <button>Enviar código</button>
                    <a href="/login">Volver</a>
                </form>""");
    }

    static String reset(String theme, Message message) {
        return card(theme, message, """
                <form class="stack" method="post" action="/reset">
                    <p class="sub">Si el email está registrado, recibirás un código. Escríbelo aquí con tu contraseña nueva.</p>
                    <input name="code" placeholder="Código recibido" autocomplete="one-time-code" required autofocus>
                    <input name="password" type="password" placeholder="Contraseña nueva" autocomplete="new-password" required>
                    <button>Cambiar contraseña</button>
                    <a href="/login">Volver</a>
                </form>""");
    }

    private static String card(String theme, Message message, String content) {
        return Html.page(theme, """
                <main class="card">
                    <h1>♞ ULPGC Chess</h1>
                    <p class="sub">Ajedrez multijugador en tiempo real</p>
                    %s
                    %s
                </main>""".formatted(content, Html.message(message)));
    }
}
