package farm.gfx;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

import static farm.gfx.Sprites.*;

// Sprite của thế giới.
public final class WorldSprites {
    private WorldSprites() {}

    public static BufferedImage soil(boolean wet) {
        return cached("soil" + wet, () -> {
            BufferedImage im = make(16, 16);
            Graphics2D g = gfx(im);
            int base = wet ? 0x5C3B1E : 0x8B5A2B, dark = wet ? 0x3F2610 : 0x6A4120, light = wet ? 0x74502C : 0xA87640;
            rect(g, base, 0, 0, 16, 16);
            for (int y = 2; y < 16; y += 5) {
                rect(g, light, 0, y - 1, 16, 1);
                rect(g, dark, 0, y, 16, 2);
            }
            Random r = new Random(wet ? 5 : 9);
            for (int i = 0; i < 10; i++) dot(g, r.nextBoolean() ? light : dark, r.nextInt(16), r.nextInt(16));
            rect(g, dark, 15, 0, 1, 16);
            rect(g, dark, 0, 15, 16, 1);
            g.dispose();
            return im;
        });
    }

    public static BufferedImage mound() {
        return cached("mound", () -> {
            BufferedImage im = make(16, 16);
            Graphics2D g = gfx(im);
            oval(g, 0x7A4A25, 2, 5, 12, 9);
            oval(g, 0x8B5A2B, 3, 5, 10, 6);
            oval(g, 0xA87640, 5, 6, 5, 2);
            g.dispose();
            return im;
        });
    }

    public static BufferedImage fenceH() {
        return cached("fenceH", () -> {
            BufferedImage im = make(16, 16);
            Graphics2D g = gfx(im);
            rect(g, 0xC98A4B, 0, 5, 16, 2);
            rect(g, 0xC98A4B, 0, 9, 16, 2);
            rect(g, 0x8A5A2B, 0, 7, 16, 1);
            rect(g, 0x8A5A2B, 0, 11, 16, 1);
            rect(g, 0xB07840, 6, 2, 4, 12);
            rect(g, 0xD9A05B, 6, 2, 4, 1);
            rect(g, 0x7A4A22, 9, 3, 1, 11);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage fenceV() {
        return cached("fenceV", () -> {
            BufferedImage im = make(16, 16);
            Graphics2D g = gfx(im);
            rect(g, 0xC98A4B, 7, 0, 2, 16);
            rect(g, 0x8A5A2B, 9, 0, 1, 16);
            rect(g, 0xB07840, 5, 4, 6, 9);
            rect(g, 0xD9A05B, 5, 4, 6, 2);
            rect(g, 0x7A4A22, 5, 12, 6, 1);
            g.dispose();
            return outline(im);
        });
    }
 public static BufferedImage cornerFence(int corner) {
        int c = Math.floorMod(corner - 1, 4) + 1;
        return cached("cornerFence" + c, () -> {
            BufferedImage im = make(16, 16);
            Graphics2D g = gfx(im);
            boolean right = c % 2 == 1;
            boolean south = c <= 2;

            int hx = right ? 10 : 0;
            for (int i = 0; i < 2; i++) {
                rect(g, 0xC98A4B, hx, 5 + i * 4, 6, 2);
                rect(g, 0x8A5A2B, hx, 7 + i * 4, 6, 1);
            }

            int vy = south ? 13 : 0;
            rect(g, 0xC98A4B, 7, vy, 2, 3);
            rect(g, 0x8A5A2B, 9, vy, 1, 3);

            int py = south ? 2 : 3;
            rect(g, 0xB07840, 5, py, 6, 11);
            rect(g, 0xD9A05B, 5, py, 6, 2);
            rect(g, 0x7A4A22, 10, py + 2, 1, 9);
            rect(g, 0x7A4A22, 5, py + 10, 5, 1);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage gateFence(boolean railsRight) {
        return cached("gateFence" + railsRight, () -> {
            BufferedImage im = make(16, 16);
            Graphics2D g = gfx(im);

            int hx = railsRight ? 10 : 0;
            for (int i = 0; i < 2; i++) {
                rect(g, 0xC98A4B, hx, 5 + i * 4, 6, 2);
                rect(g, 0x8A5A2B, hx, 7 + i * 4, 6, 1);
            }

            rect(g, 0xB07840, 5, 2, 6, 11);
            rect(g, 0xD9A05B, 5, 2, 6, 2);
            rect(g, 0x7A4A22, 10, 4, 1, 9);
            rect(g, 0x7A4A22, 5, 12, 5, 1);
            g.dispose();
            return outline(im);
        });
    }


    public static BufferedImage lockSign() {
        return cached("lockSign", () -> {
            BufferedImage im = make(18, 26);
            Graphics2D g = gfx(im);
            rect(g, 0x8A5A2A, 8, 10, 2, 14);
            rect(g, 0xC99A5B, 2, 2, 14, 11);
            rect(g, 0xA87A3E, 2, 11, 14, 2);
            rect(g, 0x999999, 7, 4, 1, 3);
            rect(g, 0x999999, 10, 4, 1, 3);
            rect(g, 0x999999, 7, 3, 4, 1);
            rect(g, 0xE8C050, 6, 7, 6, 5);
            dot(g, 0x5A3A10, 8, 9);
            dot(g, 0x5A3A10, 9, 9);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage crate() {
        return cached("crate", () -> {
            BufferedImage im = make(16, 16);
            Graphics2D g = gfx(im);
            rect(g, 0xC48A4E, 1, 1, 14, 14);
            rect(g, 0x7A4A22, 1, 1, 14, 2);
            rect(g, 0x7A4A22, 1, 13, 14, 2);
            rect(g, 0x7A4A22, 1, 1, 2, 14);
            rect(g, 0x7A4A22, 13, 1, 2, 14);
            for (int i = 0; i < 10; i++) {
                dot(g, 0x8A5A2B, 3 + i, 3 + i);
                dot(g, 0x8A5A2B, 3 + i, 12 - i);
            }
            rect(g, 0xD9A05B, 3, 3, 1, 1);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage barrel() {
        return cached("barrel", () -> {
            BufferedImage im = make(14, 18);
            Graphics2D g = gfx(im);
            oval(g, 0xA0632F, 1, 2, 12, 15);
            rect(g, 0xB87840, 4, 4, 2, 11);
            rect(g, 0x5A3A1E, 2, 6, 10, 1);
            rect(g, 0x5A3A1E, 2, 12, 10, 1);
            oval(g, 0xD4A060, 2, 1, 10, 5);
            oval(g, 0x8A5A2B, 4, 2, 6, 3);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage pot(int variant) {
        int v = Math.floorMod(variant, 4);
        return cached("pot" + v, () -> {
            BufferedImage im = make(18, 18);
            Graphics2D g = gfx(im);
            oval(g, 0x8A6A4A, 2, 5, 14, 12);
            oval(g, 0x5A4A5A, 2, 4, 14, 8);
            switch (v) {
                case 0:
                    oval(g, 0x4E9A3A, 4, 5, 10, 5);
                    oval(g, 0x78C040, 6, 5, 5, 3);
                    break;
                case 1:
                    oval(g, 0x2E9A9A, 4, 5, 10, 5);
                    oval(g, 0x4AC8C0, 7, 5, 4, 3);
                    break;
                case 2:
                    oval(g, 0x4A3226, 4, 5, 10, 5);
                    break;
                default:
                    oval(g, 0x4E9A3A, 4, 5, 10, 5);
                    dot(g, 0xF28A1E, 6, 5);
                    dot(g, 0xF2C230, 10, 6);
                    dot(g, 0xE0507A, 8, 7);
            }
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage lamp() {
        return cached("lamp", () -> {
            BufferedImage im = make(12, 32);
            Graphics2D g = gfx(im);
            rect(g, 0x3E3A48, 5, 12, 2, 17);
            rect(g, 0x3E3A48, 3, 28, 6, 2);
            rect(g, 0x2E2A36, 2, 2, 8, 2);
            rect(g, 0x2E2A36, 3, 0, 6, 2);
            rect(g, 0x2E2A36, 2, 3, 8, 10);
            rect(g, 0xFFD870, 3, 4, 6, 8);
            rect(g, 0xFFF0B0, 4, 5, 2, 4);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage hut() {
        return cached("hut", () -> {
            BufferedImage im = make(48, 38);
            Graphics2D g = gfx(im);
            rect(g, 0xC99A5B, 5, 18, 38, 18);
            for (int x = 5; x < 43; x += 5) rect(g, 0xA87A3E, x, 18, 1, 18);
            rect(g, 0x8A5A2B, 5, 34, 38, 2);
            poly(g, 0xB0532B, 1, 20, 24, 2, 47, 20);
            poly(g, 0xC26B3B, 5, 20, 24, 5, 43, 20);
            for (int i = 0; i < 4; i++) rect(g, 0x8A3E1E, 6 + i * 2, 18 - i * 4, 36 - i * 4, 1);
            rect(g, 0x4E2C16, 19, 24, 10, 12);
            rect(g, 0x2E1A0C, 21, 26, 6, 10);
            rect(g, 0xF0D060, 8, 30, 8, 5);
            rect(g, 0xD8B840, 32, 31, 8, 4);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage house() {
        return cached("house", () -> {
            BufferedImage im = make(128, 96);
            Graphics2D g = gfx(im);
            for (int row = 0; row < 8; row++) {
                int y = 2 + row * 6;
                rect(g, row % 2 == 0 ? 0xA9552C : 0x9B4A26, 2, y, 124, 6);
                rect(g, 0xC26B3B, 2, y, 124, 1);
                rect(g, 0x7A3819, 2, y + 5, 124, 1);
                for (int x = 2 + (row % 2) * 10; x < 126; x += 20) rect(g, 0x7A3819, x, y, 1, 5);
            }
            rect(g, 0x6B2F18, 2, 2, 124, 2);
            rect(g, 0x5B2A16, 0, 50, 128, 4);
            rect(g, 0x7E3A1E, 0, 50, 128, 1);
            rect(g, 0xE9DAB0, 6, 54, 116, 28);
            rect(g, 0xC9B98C, 6, 54, 116, 4);
            rect(g, 0xA09280, 4, 80, 120, 12);
            rect(g, 0xB4A692, 4, 80, 120, 2);
            for (int i = 0; i < 15; i++) {
                rect(g, 0x8A7C6A, 4 + i * 8 + (i % 2) * 3, 84, 5, 1);
                rect(g, 0x8A7C6A, 8 + i * 8, 88, 5, 1);
                dot(g, 0x8A7C6A, 4 + i * 8, 83);
            }
            window(g, 18, 60);
            window(g, 90, 60);
            rect(g, 0x3E2412, 55, 59, 18, 33);
            rect(g, 0x6A3E1F, 57, 61, 14, 31);
            for (int x = 60; x < 70; x += 4) rect(g, 0x55321A, x, 61, 1, 31);
            rect(g, 0x8A5A2B, 57, 61, 14, 1);
            dot(g, 0xE8C050, 68, 78);
            rect(g, 0xE8C050, 68, 79, 1, 1);
            rect(g, 0x8A7B6A, 50, 92, 28, 4);
            rect(g, 0xA09280, 50, 92, 28, 1);
            g.dispose();
            return outline(im);
        });
    }

    private static void window(Graphics2D g, int x, int y) {
        rect(g, 0xC0432B, x, y, 22, 16);
        rect(g, 0x8ACBE6, x + 2, y + 2, 18, 12);
        rect(g, 0xB8E4F4, x + 2, y + 2, 5, 3);
        rect(g, 0xC0432B, x + 10, y + 2, 2, 12);
        rect(g, 0xC0432B, x + 2, y + 7, 18, 2);
        rect(g, 0x8A2E1C, x - 1, y + 15, 24, 2);
    }

    public static BufferedImage shopBack() {
        return cached("shopBack", () -> {
            BufferedImage im = make(128, 96);
            Graphics2D g = gfx(im);
            rect(g, 0x8F5A33, 4, 54, 120, 40);
            for (int y = 54; y < 94; y += 5) {
                rect(g, ((y - 54) / 5) % 2 == 0 ? 0x9C6539 : 0x8A5430, 4, y, 120, 4);
                rect(g, 0x6E4326, 4, y + 4, 120, 1);
            }
            rect(g, 0x5A3620, 4, 54, 120, 8);
            rect(g, 0x6E4326, 92, 58, 30, 26);
            rect(g, 0x3E2412, 94, 60, 26, 22);
            Random r = new Random(77);
            int[] cols = {0x2F7A5A, 0xB8483A, 0x3A5AA8, 0xD8B040, 0x7A4A9A, 0x4A9A4A};
            for (int shelf = 0; shelf < 3; shelf++) {
                int sy = 60 + shelf * 7;
                for (int x = 95; x < 119; x += 3) {
                    int h = 4 + r.nextInt(3);
                    rect(g, cols[r.nextInt(cols.length)], x, sy + 6 - h, 2, h);
                }
                rect(g, 0x8A5A2B, 94, sy + 6, 26, 1);
            }
            oval(g, 0x4A3050, 8, 64, 26, 20);
            oval(g, 0x2E1C34, 8, 64, 26, 9);
            oval(g, 0xD8542A, 11, 66, 20, 6);
            dot(g, 0xFFB070, 16, 68);
            dot(g, 0xFFB070, 24, 67);
            for (int side = 0; side < 2; side++) {
                int px = side == 0 ? 2 : 94;
                rect(g, 0x8E3A5C, px, 12, 32, 40);
                for (int x = px; x < px + 32; x += 4) {
                    rect(g, 0xA84A72, x, 12, 2, 40);
                    rect(g, 0x6E2A46, x + 3, 12, 1, 40);
                }
                rect(g, 0xB85A82, px, 12, 32, 2);
                rect(g, 0x5E2440, px, 50, 32, 4);
            }
            Polygon gable = new Polygon(new int[]{26, 64, 102}, new int[]{54, 0, 54}, 3);
            g.setColor(new Color(0xB86A38));
            g.fillPolygon(gable);
            Shape old = g.getClip();
            g.setClip(gable);
            for (int y = 4; y < 54; y += 6) {
                rect(g, 0x8E5228, 0, y, 128, 1);
                for (int x = 26 + ((y / 6) % 2) * 9; x < 102; x += 18) rect(g, 0x8E5228, x, y, 1, 6);
            }
            g.setClip(old);
            poly(g, 0x3A2214, 64, 12, 74, 22, 64, 32, 54, 22);
            poly(g, 0x8A4A2A, 64, 15, 71, 22, 64, 29, 57, 22);
            rect(g, 0x7A4220, 28, 50, 72, 4);
            rect(g, 0x5E3018, 28, 53, 72, 1);
            flask(g, 40, 58, 0x7FE0E8);
            flask(g, 84, 60, 0xE8A0F0);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage shopFront() {
        return cached("shopFront", () -> {
            BufferedImage im = make(128, 96);
            Graphics2D g = gfx(im);
            rect(g, 0x3A2E3D, 18, 68, 92, 12);
            rect(g, 0x4E7CC4, 18, 68, 92, 1);
            rect(g, 0x4E7CC4, 18, 79, 92, 1);
            rect(g, 0x4E7CC4, 18, 68, 1, 12);
            rect(g, 0x4E7CC4, 109, 68, 1, 12);
            rect(g, 0xB06A34, 18, 80, 92, 8);
            rect(g, 0xC98048, 18, 80, 92, 1);
            rect(g, 0x7A4520, 18, 86, 92, 2);
            for (int x = 22; x < 108; x += 14) rect(g, 0x8A5028, x, 81, 1, 5);
            flask(g, 24, 62, 0x7FE0E8);
            flask(g, 32, 64, 0x7FE0E8);
            flask(g, 28, 68, 0x7FE0E8);
            rect(g, 0xE8E0C8, 54, 70, 12, 7);
            rect(g, 0x8A6A3A, 54, 70, 1, 7);
            rect(g, 0x3A2E3D, 75, 69, 9, 8);
            rect(g, 0x6A5A7A, 76, 70, 7, 6);
            rect(g, 0xF0E6C8, 90, 71, 8, 5);
            rect(g, 0x8E5A30, 42, 88, 44, 4);
            rect(g, 0x7A4A28, 46, 92, 36, 4);
            rect(g, 0xA8703C, 42, 88, 44, 1);
            g.dispose();
            return outline(im);
        });
    }

    private static void flask(Graphics2D g, int x, int y, int col) {
        oval(g, col, x, y + 3, 7, 7);
        rect(g, col, x + 2, y, 3, 5);
        rect(g, 0xA8703C, x + 2, y - 1, 3, 2);
        dot(g, 0xFFFFFF, x + 2, y + 5);
    }
}
