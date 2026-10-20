package kiru.swing.hud;

public record SuggestionPopupLayout(int x, int y, int width, int rows) {
    public static final int ROW = 20;
    public static int limit(int height, int requested) { return Math.min(requested, Math.max(1, (height - 108) / ROW)); }
    public static SuggestionPopupLayout fit(int screenWidth, int screenHeight, int anchorX, int textWidth, int count, int requested) {
        int rows = Math.min(count, limit(screenHeight, requested));
        int width = Math.min(Math.max(220, textWidth + 78), screenWidth - 24);
        return new SuggestionPopupLayout(Math.clamp(anchorX, 12, Math.max(12, screenWidth - width - 12)), screenHeight - 64 - rows * ROW, width, rows);
    }
    public int rowAt(double mx, double my) {
        if (mx < x || mx >= x + width || my < y || my >= y + rows * ROW) { return -1; }
        return (int) ((my - y) / ROW);
    }
    public boolean chromeContains(double mx, double my) { return mx >= x - 6 && mx < x + width + 6 && my >= y - 30 && my < y + rows * ROW + 24; }
}
