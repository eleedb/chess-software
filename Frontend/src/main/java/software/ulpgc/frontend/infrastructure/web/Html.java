package software.ulpgc.frontend.infrastructure.web;

/** Parts shared by all the pages. */
final class Html {
    private Html() {
    }

    /** Full page. @param theme CSS class with the board colors */
    static String page(String theme, String head, String body) {
        return """
                <!DOCTYPE html>
                <html lang="en">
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

    /** Puts text written by a user inside the page without it being interpreted as HTML. */
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    /** Notice shown only once, on the next page. */
    record Message(String text, boolean ok) {
    }
}
