package farm.gfx;

import java.awt.*;
import java.awt.image.BufferedImage;

import static farm.gfx.Sprites.*;

// máng ăn 
public final class TroughSprites {
    private TroughSprites() {}

    public static final int W = 34, H = 24, LEVELS = 5;

    // mức độ đầy (0->4)
    public static int level(int amount, int max) {
        if (amount <= 0) return 0;
        return Math.max(1, Math.min(LEVELS - 1, (int) Math.ceil(amount * (LEVELS - 1) / (double) max)));
    }

    public static BufferedImage trough(int level) {
        int lv = Math.max(0, Math.min(LEVELS - 1, level));
        return cached("trough" + lv, () -> {
            BufferedImage im = make(W, H);
            Graphics2D g = gfx(im);
            int wood = 0xA8763E, woodD = 0x6A4220, woodL = 0xC89658, woodLL = 0xE0B070;
            g.setColor(new Color(0, 0, 0, 55));
            g.fillOval(1, 17, 32, 6);
            rect(g, woodD, 4, 14, 4, 6);
            rect(g, wood, 4, 14, 2, 6);
            rect(g, woodD, 26, 14, 4, 6);
            rect(g, wood, 26, 14, 2, 6);

            rect(g, 0x4A2C14, 3, 6, 28, 4);
            if (lv > 0) heap(g, lv);
            rect(g, wood, 2, 9, 30, 8);
            rect(g, woodL, 2, 9, 30, 2);
            rect(g, woodLL, 2, 9, 30, 1);
            rect(g, woodD, 2, 16, 30, 1);
            for (int x = 8; x < 30; x += 7) rect(g, woodD, x, 11, 1, 5);
            rect(g, woodD, 2, 9, 1, 8);
            rect(g, woodD, 31, 9, 1, 8);
            if (lv == LEVELS - 1) {
                dot(g, 0xF0D060, 6, 18);
                dot(g, 0xC8A030, 9, 19);
                dot(g, 0xF0D060, 25, 18);
            }
            g.dispose();
            return outline(im);
        });
    }

    private static void heap(Graphics2D g, int lv) {
        int hay = 0xC8A030, mid = 0xE0BC40, hi = 0xF4D868, spark = 0xFFF0A0, dark = 0xA07818;
        int top = new int[]{9, 7, 5, 2}[lv - 1];
        if (lv == 1) {
            rect(g, hay, 5, 8, 24, 2);
            for (int x = 6; x < 28; x += 3) dot(g, x % 2 == 0 ? hi : mid, x, 8);
            return;
        }
        int inset = new int[]{0, 5, 3, 1}[lv - 1];
        oval(g, dark, 3 + inset, top + 1, 28 - inset * 2, 12);
        oval(g, hay, 3 + inset, top, 28 - inset * 2, 11);
        oval(g, mid, 6 + inset, top, 22 - inset * 2, 8);
        oval(g, hi, 10 + inset, top + 1, 12 - inset * 2, 4);
        for (int i = 0; i < 5 + lv * 2; i++) {
            int x = 6 + (i * 7 + lv * 3) % 22, y = top + 2 + (i * 5) % Math.max(3, 9 - top / 2);
            dot(g, i % 3 == 0 ? spark : i % 3 == 1 ? hi : dark, x, Math.min(y, 9));
        }
    }
}
