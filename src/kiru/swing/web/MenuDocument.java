package kiru.swing.web;

import java.util.regex.Pattern;

/** Expand each placeholder once. Avoid repeatedly copying the embedded background and fonts. */
final class MenuDocument {
    private static final Pattern ASSETS = Pattern.compile("\\{\\{(FONT|SUMMIT|LOGO)\\}\\}");

    static String assemble(String page, String css, String script, String font, String summit, String logo) {
        int style = page.indexOf("{{CSS}}");
        int code = page.indexOf("{{SCRIPT}}");
        if (style < 0 || code < style + 7) throw new IllegalArgumentException("Invalid web UI template");
        var html = new StringBuilder(page.length() + css.length() + script.length() + font.length()
            + summit.length() + 2 * logo.length());
        html.append(page, 0, style);
        int start = 0;
        var tokens = ASSETS.matcher(css);
        while (tokens.find()) {
            html.append(css, start, tokens.start());
            html.append(switch (tokens.group(1)) {
                case "FONT" -> font;
                case "SUMMIT" -> summit;
                default -> logo;
            });
            start = tokens.end();
        }
        html.append(css, start, css.length());
        return html.append(page, style + 7, code).append(script).append(page, code + 10, page.length()).toString();
    }

    private MenuDocument() {}
}
