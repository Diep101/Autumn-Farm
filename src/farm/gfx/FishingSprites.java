package farm.gfx;

import farm.item.Product;

import java.awt.*;
import java.awt.image.BufferedImage;

import static farm.gfx.Sprites.*;

// Sprite câu cá.
public final class FishingSprites {
    private FishingSprites() {}

    public static BufferedImage fishIcon(Product p) {
        return cached("fish" + p, () -> {
            BufferedImage im = make(12, 12);
            Graphics2D g = gfx(im);
            int body, belly, fin;
            switch (p) {
                case FISH_CRUCIAN: body = 0xB5BE9A; belly = 0xDDE2C8; fin = 0x8E9876; break;
                case FISH_PERCH:   body = 0x86A845; belly = 0xCFE08A; fin = 0xE8802A; break;
                case FISH_CARP:    body = 0xC8943C; belly = 0xEBC878; fin = 0x9A6A24; break;
                case FISH_SALMON:  body = 0xE8806A; belly = 0xF8C4B4; fin = 0xC85A48; break;
                default:           body = 0xF2802A; belly = 0xFFD070; fin = 0xFFB050; break;
            }
            poly(g, fin, 9, 6, 11, 3, 11, 9);
            oval(g, body, 1, 3, 9, 7);
            oval(g, belly, 2, 7, 7, 3);
            rect(g, fin, 5, 2, 3, 2);
            dot(g, 0x2A1A10, 3, 5);
            dot(g, 0xFFFFFF, 3, 4);
            if (p == Product.FISH_PERCH) {
                rect(g, 0x4E6A22, 5, 4, 1, 5);
                rect(g, 0x4E6A22, 7, 4, 1, 5);
            } else if (p == Product.FISH_CARP) {
                dot(g, 0x9A6A24, 5, 6);
                dot(g, 0x9A6A24, 7, 5);
                dot(g, 0x9A6A24, 7, 7);
            } else if (p == Product.FISH_SALMON) {
                rect(g, 0xF4F0E6, 2, 4, 2, 4);
            } else if (p == Product.FISH_KOI) {
                rect(g, 0xFFFFFF, 4, 4, 3, 3);
                dot(g, 0xD8342A, 5, 5);
                dot(g, 0xFFE070, 8, 6);
            }
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage rodIcon() {
        return cached("rodIcon", () -> {
            BufferedImage im = make(12, 12);
            Graphics2D g = gfx(im);
            for (int i = 0; i < 9; i++) dot(g, 0xA8763E, 1 + i, 10 - i);
            for (int i = 0; i < 8; i++) dot(g, 0xC89658, 2 + i, 10 - i);
            rect(g, 0xF4F0E6, 10, 2, 1, 7);
            rect(g, 0xD8342A, 9, 8, 3, 2);
            dot(g, 0xFFFFFF, 10, 8);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage baitIcon() {
        return cached("baitIcon", () -> {
            BufferedImage im = make(12, 12);
            Graphics2D g = gfx(im);
            rect(g, 0x9A7A4A, 2, 5, 8, 6);
            rect(g, 0xC8A86A, 2, 5, 8, 2);
            rect(g, 0x6A4A22, 2, 10, 8, 1);
            for (int[] p : new int[][]{{3, 3}, {4, 2}, {5, 3}, {6, 2}, {7, 3}, {8, 2}}) dot(g, 0xE8788A, p[0], p[1]);
            dot(g, 0xB8485A, 6, 3);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage pier() {
        return cached("pier", () -> {
            BufferedImage im = make(64, 48);
            Graphics2D g = gfx(im);
            int base = 0xC4944F, dark = 0x8A5E30, light = 0xD8AC68;
            g.setColor(new Color(10, 30, 60, 70));
            g.fillRect(19, 4, 32, 30);
            g.fillRect(3, 36, 62, 12);
            boolean[] walkway = {true};
            for (int part = 0; part < 2; part++) {
                int x0 = part == 0 ? 16 : 0, y0 = part == 0 ? 0 : 32, w = part == 0 ? 32 : 64, h = part == 0 ? 33 : 16;
                rect(g, base, x0, y0, w, h);
                for (int y = y0 + 3; y < y0 + h; y += 4) rect(g, dark, x0, y, w, 1);
                for (int y = y0; y < y0 + h; y += 4) rect(g, light, x0, y, w, 1);
                for (int y = y0; y < y0 + h; y += 8) rect(g, dark, x0 + 7 + (y % 3) * 6, y, 1, 4);
                rect(g, dark, x0, y0, 2, h);
                rect(g, dark, x0 + w - 2, y0, 2, h);
            }
            rect(g, dark, 0, 46, 64, 2);
            for (int[] p : new int[][]{{0, 32}, {62, 32}, {0, 44}, {62, 44}, {16, 0}, {46, 0}}) {
                rect(g, 0x6A4220, p[0], p[1] - 3, 3, 8);
                rect(g, 0xB88848, p[0], p[1] - 3, 3, 2);
            }
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage stall() {
        return cached("fishStall", () -> {
            BufferedImage im = make(32, 36);
            Graphics2D g = gfx(im);
            rect(g, 0x8A5A2A, 2, 12, 2, 22);
            rect(g, 0x8A5A2A, 28, 12, 2, 22);
            rect(g, 0xC48A4E, 2, 22, 28, 12);
            rect(g, 0x7A4A22, 2, 22, 28, 2);
            rect(g, 0x7A4A22, 2, 32, 28, 2);
            for (int x = 6; x < 28; x += 6) rect(g, 0x9A6A32, x, 24, 1, 8);
            for (int i = 0; i < 8; i++) {
                rect(g, i % 2 == 0 ? 0x4E9A38 : 0xF4EBD0, i * 4, 4, 4, 9);
                rect(g, i % 2 == 0 ? 0x3C7A2A : 0xD8CDAA, i * 4, 12, 4, 2);
            }
            rect(g, 0x6A4A22, 0, 3, 32, 2);
            rect(g, 0xF4EBD0, 9, 15, 14, 6);
            rect(g, 0x8A5A2A, 9, 15, 14, 1);
            rect(g, 0x8A5A2A, 9, 20, 14, 1);
            oval(g, 0x4F9FD0, 12, 16, 6, 4);
            poly(g, 0x4F9FD0, 18, 18, 21, 16, 21, 20);
            for (int i = 0; i < 9; i++) dot(g, 0xE0C080, 24 - i / 3 * 0 + (i % 3), 18 - i / 3);
            rect(g, 0xE8788A, 6, 19, 3, 2);
            g.dispose();
            return outline(im);
        });
    }
}
