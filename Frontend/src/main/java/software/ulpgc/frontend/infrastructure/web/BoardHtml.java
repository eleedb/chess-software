package software.ulpgc.frontend.infrastructure.web;

import software.ulpgc.frontend.architecture.application.LiveGame;
import software.ulpgc.frontend.architecture.model.GameState;
import software.ulpgc.frontend.architecture.model.PieceType;
import software.ulpgc.frontend.architecture.model.Position;
import software.ulpgc.frontend.architecture.model.Side;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Draws the board and the capture animation. Each square is a button that sends its name ("e2"). */
class BoardHtml {
    // The last character of the pawn prevents the browser from drawing it as an emoji
    private static final Map<PieceType, String> GLYPHS = Map.of(PieceType.KING, "♚", PieceType.QUEEN, "♛",
            PieceType.ROOK, "♜", PieceType.BISHOP, "♝", PieceType.KNIGHT, "♞", PieceType.PAWN, "♟︎");
    private static final String[] SPARK_COLORS = {"#ffd24a", "#ff9f43", "#ff6b6b", "#fff"};
    private static final int SPARKS = 14;

    private final LiveGame game;

    BoardHtml(LiveGame game) {
        this.game = game;
    }

    static String glyph(PieceType type) {
        return GLYPHS.get(type);
    }

    /** CSS class for the color of a piece. */
    static String css(Side side) {
        return side == Side.WHITE ? "w" : "b";
    }

    /** @param shake true to make the board shake (on a capture) */
    String board(boolean shake) {
        StringBuilder squares = new StringBuilder();
        for (int row = 0; row < 8; row++)
            for (int column = 0; column < 8; column++)
                squares.append(square(column, row));
        return """
                <form id="board" class="%s" method="post" action="/game/select" target="background">%s</form>"""
                .formatted(shake ? "shake" : "", squares);
    }

    private String square(int column, int row) {
        String name = nameAt(column, row);
        Character piece = game.position().pieceAt(name);
        String content = piece == null ? "" : "<span class=\"piece %s\">%s</span>"
                .formatted(css(Position.sideOf(piece)), glyph(PieceType.of(piece)));
        if (row == 7) content += "<span class=\"coord f\">" + name.charAt(0) + "</span>";
        if (column == 0) content += "<span class=\"coord r\">" + name.charAt(1) + "</span>";
        return "<button class=\"sq %s\" name=\"square\" value=\"%s\">%s</button>"
                .formatted(classes(name, piece, (column + row) % 2 == 0), name, content);
    }

    private String classes(String name, Character piece, boolean light) {
        GameState state = game.state();
        GameState.LastMove last = state.lastMove();
        String classes = light ? "l" : "d";
        if (last != null && (name.equals(last.from()) || name.equals(last.to()))) classes += " last";
        if (name.equals(game.selected())) classes += " sel";
        if (state.inCheck() && piece != null && piece == (state.turn() == Side.WHITE ? 'K' : 'k')) classes += " check";
        if (game.legalTargets().contains(name)) classes += piece == null ? " dot" : " cap";
        return classes;
    }

    /** Name of the square shown at that column and row. When playing Black, the board is rotated. */
    private String nameAt(int column, int row) {
        boolean white = game.bottomSide() == Side.WHITE;
        char file = (char) ('a' + (white ? column : 7 - column));
        int rank = white ? 8 - row : row + 1;
        return "" + file + rank;
    }

    /**
     * The captured piece jumps, spins and flies to the tray of the player who took it, with a ring and sparks.
     * This only says where it starts and ends (in squares); the motion is in styles.css.
     */
    String captureEffect(GameState.Capture capture) {
        boolean white = game.bottomSide() == Side.WHITE;
        int file = capture.square().charAt(0) - 'a', rank = capture.square().charAt(1) - '1';
        int column = white ? file : 7 - file, row = white ? 7 - rank : rank;
        int trayRow = capture.color() == game.bottomSide() ? -1 : 8; // the rival's tray is at the top

        StringBuilder sparks = new StringBuilder();
        for (int i = 0; i < SPARKS; i++) sparks.append(spark(SPARK_COLORS[i % SPARK_COLORS.length]));
        return """
                <div class="fx" style="--column:%d; --row:%d; --to-column:%d; --to-row:%d">
                    <div class="fx-ring"></div>%s<div class="fx-piece %s">%s</div></div>""".formatted(
                column, row, -column, trayRow - row, sparks, css(capture.color()), glyph(capture.piece()));
    }

    /** A spark that flies in a random direction. */
    private static String spark(String color) {
        double angle = ThreadLocalRandom.current().nextDouble(2 * Math.PI);
        double distance = ThreadLocalRandom.current().nextDouble(0.6, 1.4);
        return String.format(Locale.ROOT, "<i style=\"--x:%.2f; --y:%.2f; background:%s\"></i>",
                Math.cos(angle) * distance, Math.sin(angle) * distance, color);
    }
}
