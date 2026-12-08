package farm.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

public final class Ui {
    private Ui() {}

    public static final Color PANEL = new Color(0xF3E4C4);
    public static final Color PANEL_D = new Color(0xE0C99A);
    public static final Color BORDER = new Color(0x8A5A3A);
    public static final Color BORDER_D = new Color(0x5E3A22);
    public static final Color TEXT = new Color(0x4A2E1A);
    public static final Color TEXT_L = new Color(0xFFF6E0);
    public static final Color RED = new Color(0xD8342A);
    public static final Color GREEN = new Color(0x4E9A38);
    public static final Color GOLD = new Color(0xF2B824);

    private static final Map<Integer, Font> FONTS = new HashMap<>();

    public static Font font(int size) {
        return FONTS.computeIfAbsent(size, s -> new Font(Font.DIALOG, Font.BOLD, s));
    }

    public static void panel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRoundRect(x + 3, y + 5, w, h, 22, 22);
        g.setColor(BORDER_D);
        g.fillRoundRect(x - 2, y - 2, w + 4, h + 4, 22, 22);
        g.setColor(BORDER);
        g.fillRoundRect(x, y, w, h, 20, 20);
        g.setColor(PANEL);
        g.fillRoundRect(x + 4, y + 4, w - 8, h - 8, 16, 16);
        g.setColor(PANEL_D);
        g.fillRoundRect(x + 4, y + h - 14, w - 8, 10, 10, 10);
        g.setColor(PANEL);
        g.fillRoundRect(x + 4, y + 4, w - 8, h - 16, 16, 16);
    }

    public static void pill(Graphics2D g, int x, int y, int w, int h, Color fill) {
        g.setColor(new Color(0, 0, 0, 70));
        g.fillRoundRect(x + 2, y + 3, w, h, h, h);
        g.setColor(BORDER_D);
        g.fillRoundRect(x - 2, y - 2, w + 4, h + 4, h + 4, h + 4);
        g.setColor(fill);
        g.fillRoundRect(x, y, w, h, h, h);
    }

    public static void circle(Graphics2D g, int cx, int cy, int r, boolean selected) {
        g.setColor(new Color(0, 0, 0, 60));
        g.fillOval(cx - r + 2, cy - r + 4, r * 2, r * 2);
        g.setColor(selected ? GOLD : BORDER_D);
        g.fillOval(cx - r - 3, cy - r - 3, r * 2 + 6, r * 2 + 6);
        g.setColor(BORDER);
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.setColor(selected ? new Color(0xFFF0C0) : PANEL);
        g.fillOval(cx - r + 4, cy - r + 4, r * 2 - 8, r * 2 - 8);
    }

    public static void text(Graphics2D g, String s, int x, int y, int size, Color c) {
        g.setFont(font(size));
        g.setColor(new Color(0, 0, 0, 90));
        g.drawString(s, x + 2, y + 2);
        g.setColor(c);
        g.drawString(s, x, y);
    }

    public static void ink(Graphics2D g, String s, int x, int y, int size, Color c) {
        g.setFont(font(size));
        g.setColor(c);
        g.drawString(s, x, y);
    }

    public static int width(Graphics2D g, String s, int size) {
        return g.getFontMetrics(font(size)).stringWidth(s);
    }

    public static void centered(Graphics2D g, String s, int cx, int y, int size, Color c) {
        text(g, s, cx - width(g, s, size) / 2, y, size, c);
    }

    public static void inkCentered(Graphics2D g, String s, int cx, int y, int size, Color c) {
        ink(g, s, cx - width(g, s, size) / 2, y, size, c);
    }

    public static void bar(Graphics2D g, int x, int y, int w, int h, double frac, Color fill) {
        frac = Math.max(0, Math.min(1, frac));
        g.setColor(BORDER_D);
        g.fillRoundRect(x - 3, y - 3, w + 6, h + 6, h + 6, h + 6);
        g.setColor(new Color(0x5A3A2A));
        g.fillRoundRect(x, y, w, h, h, h);
        if (frac > 0) {
            g.setColor(fill);
            g.fillRoundRect(x, y, Math.max(h, (int) (w * frac)), h, h, h);
            g.setColor(new Color(255, 255, 255, 70));
            g.fillRoundRect(x + 3, y + 2, Math.max(h - 6, (int) (w * frac) - 6), Math.max(2, h / 3), 4, 4);
        }
    }

    public static void icon(Graphics2D g, BufferedImage im, int cx, int cy, int scale) {
        if (im == null) return;
        g.drawImage(im, cx - im.getWidth() * scale / 2, cy - im.getHeight() * scale / 2,
                im.getWidth() * scale, im.getHeight() * scale, null);
    }

    public static void heart(Graphics2D g, int cx, int cy, int size) {
        g.setColor(BORDER_D);
        g.fillOval(cx - size - 2, cy - size - 2, size + 4, size + 4);
        g.fillOval(cx - 2, cy - size - 2, size + 4, size + 4);
        g.fillPolygon(new int[]{cx - size - 3, cx + size + 3, cx}, new int[]{cy - size / 2 + 2, cy - size / 2 + 2, cy + size + 4}, 3);
        g.setColor(RED);
        g.fillOval(cx - size, cy - size, size, size);
        g.fillOval(cx, cy - size, size, size);
        g.fillPolygon(new int[]{cx - size - 1, cx + size + 1, cx}, new int[]{cy - size / 2 + 1, cy - size / 2 + 1, cy + size + 2}, 3);
        g.setColor(new Color(255, 255, 255, 120));
        g.fillOval(cx - size + 3, cy - size + 3, size / 3, size / 3);
    }
}
