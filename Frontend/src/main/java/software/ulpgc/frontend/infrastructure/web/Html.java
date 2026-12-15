package software.ulpgc.frontend.infrastructure.web;

/** Piezas comunes a todas las páginas. */
final class Html {
    private Html() {
    }

    /** Página completa. @param theme clase CSS con los colores del tablero */
    static String page(String theme, String head, String body) {
        return """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>ULPGC Chess</title>
                    <link rel="stylesheet" href="/styles.css">
                    %s
                </head>
                <body class="%s">
                %s
                </body>
                </html>""".formatted(head, theme, body);
    }

    static String page(String theme, String body) {
        return page(theme, "", body);
    }

    static String message(Message message) {
        if (message == null) return "";
        return "<div class=\"msg %s\">%s</div>".formatted(message.ok() ? "ok" : "", escape(message.text()));
    }

    /** Para poner dentro de la página un texto escrito por un usuario sin que se interprete como HTML. */
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    /** Aviso que se enseña una sola vez, en la siguiente página. */
    record Message(String text, boolean ok) {
    }
}
