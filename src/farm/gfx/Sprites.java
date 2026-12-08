package farm.gfx;

import farm.core.Direction;
import farm.item.CropType;
import farm.item.Product;
import farm.item.Tool;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

// Tạo sprite pixel-art bằng code.
public final class Sprites {
    public static final int OUT = 0x3B2314;
    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static final Map<String, BufferedImage[][]> CACHE_SHEETS = new HashMap<>();

    private Sprites() {}

    static BufferedImage cached(String key, Supplier<BufferedImage> s) {
        BufferedImage im = CACHE.get(key);
        if (im == null) {
            im = s.get();
            CACHE.put(key, im);
        }
        return im;
    }

    static BufferedImage make(int w, int h) {
        return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    }

    static Graphics2D gfx(BufferedImage im) {
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        return g;
    }

    static void rect(Graphics2D g, int rgb, int x, int y, int w, int h) {
        g.setColor(new Color(rgb));
        g.fillRect(x, y, w, h);
    }

    static void dot(Graphics2D g, int rgb, int x, int y) {
        rect(g, rgb, x, y, 1, 1);
    }

    static void oval(Graphics2D g, int rgb, int x, int y, int w, int h) {
        g.setColor(new Color(rgb));
        g.fillOval(x, y, w, h);
    }

    static void poly(Graphics2D g, int rgb, int... p) {
        int n = p.length / 2;
        int[] xs = new int[n], ys = new int[n];
        for (int i = 0; i < n; i++) {
            xs[i] = p[i * 2];
            ys[i] = p[i * 2 + 1];
        }
        g.setColor(new Color(rgb));
        g.fillPolygon(xs, ys, n);
    }

    public static BufferedImage outline(BufferedImage src) {
        return outline(src, OUT);
    }

    public static BufferedImage outline(BufferedImage src, int rgb) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage dst = make(w, h);
        int col = 0xFF000000 | rgb;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = src.getRGB(x, y);
                if ((p >>> 24) >= 128) {
                    dst.setRGB(x, y, p);
                    continue;
                }
                boolean edge = (x > 0 && (src.getRGB(x - 1, y) >>> 24) >= 128)
                        || (x < w - 1 && (src.getRGB(x + 1, y) >>> 24) >= 128)
                        || (y > 0 && (src.getRGB(x, y - 1) >>> 24) >= 128)
                        || (y < h - 1 && (src.getRGB(x, y + 1) >>> 24) >= 128);
                if (edge) dst.setRGB(x, y, col);
            }
        }
        return dst;
    }

    public static BufferedImage flip(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage dst = make(w, h);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) dst.setRGB(w - 1 - x, y, src.getRGB(x, y));
        return dst;
    }

    static BufferedImage withShadow(BufferedImage im, int sw, int sh, int fromBottom) {
        BufferedImage out = make(im.getWidth(), im.getHeight());
        Graphics2D g = gfx(out);
        g.setColor(new Color(0, 0, 0, 55));
        g.fillOval(im.getWidth() / 2 - sw / 2, im.getHeight() - sh - fromBottom, sw, sh);
        g.drawImage(im, 0, 0, null);
        g.dispose();
        return out;
    }

    public static BufferedImage[][] humanoid(Look look) {
        BufferedImage[][] out = new BufferedImage[4][4];
        for (Direction d : Direction.values())
            for (int f = 0; f < 4; f++) out[d.ordinal()][f] = humanoidFrame(look, d, f);
        return out;
    }

    private static void leg(Graphics2D g, int pants, int shoes, int x, int y, int lift) {
        int h = 6 - lift;
        rect(g, pants, x, y, 3, h - 2);
        rect(g, shoes, x, y + h - 2, 3, 2);
    }

    private static BufferedImage humanoidFrame(Look l, Direction d, int f) {
        if (d == Direction.LEFT) return flip(humanoidFrame(l, Direction.RIGHT, f));
        BufferedImage im = make(16, 24);
        Graphics2D g = gfx(im);
        int by = (f == 1 || f == 3) ? 1 : 0;
        int hy = 3 + by;
        int eye = 0x2B1B14;

        if (d == Direction.RIGHT) {
            int off = f == 1 ? 1 : f == 3 ? -1 : 0;
            leg(g, l.pantsDark, l.shoes, 7 - off, 17, off != 0 ? 1 : 0);
            leg(g, l.pants, l.shoes, 6 + off, 17, 0);
            rect(g, l.shirt, 5, 11 + by, 6, 6);
            rect(g, l.shirtDark, 5, 16 + by, 6, 1);
            if (l.dress) {
                rect(g, l.shirt, 4, 15 + by, 8, 5);
                rect(g, l.shirtDark, 4, 19 + by, 8, 1);
            }
            rect(g, l.shirtDark, 7 + off, 12 + by, 2, 4);
            rect(g, l.skin, 7 + off, 16 + by, 2, 1);
            if (l.accent != 0) {
                rect(g, l.accent, 5, 11 + by, 6, 2);
                rect(g, l.accent, 3, 12 + by, 3, 4);
            }
            rect(g, l.skin, 4, hy, 8, 8);
            dot(g, l.skin, 12, hy + 5);
            switch (l.style) {
                case BALD:
                    rect(g, l.skinDark, 6, hy + 4, 1, 2);
                    break;
                case LONG:
                    rect(g, l.hair, 4, hy - 1, 8, 4);
                    rect(g, l.hair, 3, hy, 4, 11);
                    break;
                case BUN:
                    rect(g, l.hair, 4, hy - 1, 8, 4);
                    rect(g, l.hair, 3, hy, 4, 6);
                    rect(g, l.hair, 3, hy - 3, 4, 3);
                    break;
                default:
                    rect(g, l.hair, 4, hy - 1, 8, 4);
                    rect(g, l.hair, 3, hy, 4, 6);
            }
            rect(g, eye, 10, hy + 4, 1, 2);
            if (l.glasses) rect(g, 0x40556B, 9, hy + 3, 3, 1);
        } else {
            int legOff = f == 1 ? 1 : 0, legOff2 = f == 3 ? 1 : 0;
            leg(g, l.pants, l.shoes, 5, 17, legOff);
            leg(g, l.pants, l.shoes, 8, 17, legOff2);
            rect(g, l.shirt, 4, 11 + by, 8, 6);
            rect(g, l.shirtDark, 4, 16 + by, 8, 1);
            if (l.dress) {
                rect(g, l.shirt, 3, 15 + by, 10, 5);
                rect(g, l.shirtDark, 3, 19 + by, 10, 1);
            }
            int swing = f == 1 ? -1 : f == 3 ? 1 : 0;
            rect(g, l.shirtDark, 3, 12 + by + swing, 1, 3);
            dot(g, l.skin, 3, 15 + by + swing);
            rect(g, l.shirtDark, 12, 12 + by - swing, 1, 3);
            dot(g, l.skin, 12, 15 + by - swing);
            if (l.accent != 0) {
                rect(g, l.accent, 4, 11 + by, 8, 2);
                if (d == Direction.DOWN) rect(g, l.accent, 9, 13 + by, 2, 3);
            }
            rect(g, l.skin, 4, hy, 8, 8);
            if (d == Direction.DOWN) {
                switch (l.style) {
                    case BALD:
                        dot(g, l.skinDark, 3, hy + 4);
                        dot(g, l.skinDark, 12, hy + 4);
                        break;
                    case LONG:
                        rect(g, l.hair, 3, hy - 1, 10, 4);
                        rect(g, l.hair, 3, hy + 3, 1, 9);
                        rect(g, l.hair, 12, hy + 3, 1, 9);
                        break;
                    case BUN:
                        rect(g, l.hair, 3, hy - 1, 10, 4);
                        rect(g, l.hair, 3, hy + 3, 1, 3);
                        rect(g, l.hair, 12, hy + 3, 1, 3);
                        rect(g, l.hair, 6, hy - 3, 4, 2);
                        break;
                    default:
                        rect(g, l.hair, 3, hy - 1, 10, 4);
                        rect(g, l.hair, 3, hy + 3, 1, 3);
                        rect(g, l.hair, 12, hy + 3, 1, 3);
                }
                rect(g, eye, 6, hy + 4, 1, 2);
                rect(g, eye, 9, hy + 4, 1, 2);
                dot(g, 0xE59A8A, 5, hy + 6);
                dot(g, 0xE59A8A, 10, hy + 6);
                if (l.glasses) {
                    rect(g, 0x40556B, 5, hy + 3, 3, 1);
                    rect(g, 0x40556B, 8, hy + 3, 3, 1);
                }
            } else {
                if (l.style == Look.Hair.BALD) {
                    rect(g, l.skinDark, 4, hy, 8, 1);
                } else {
                    rect(g, l.hair, 3, hy - 1, 10, 9);
                    if (l.style == Look.Hair.LONG) rect(g, l.hair, 3, hy + 8, 10, 4);
                    if (l.style == Look.Hair.BUN) rect(g, l.hair, 6, hy - 3, 4, 2);
                }
            }
        }
        g.dispose();
        return outline(im);
    }

    private static BufferedImage[][] sheet(String key, int frames, java.util.function.IntFunction<BufferedImage> f) {
        BufferedImage[][] s = CACHE_SHEETS.get(key);
        if (s == null) {
            s = new BufferedImage[2][frames];
            for (int i = 0; i < frames; i++) {
                s[0][i] = f.apply(i);
                s[1][i] = flip(s[0][i]);
            }
            CACHE_SHEETS.put(key, s);
        }
        return s;
    }

    public static BufferedImage[][] chicken() {
        return sheet("chicken", 3, f -> {
            BufferedImage im = make(16, 15);
            Graphics2D g = gfx(im);
            int a = f == 1 ? 1 : 0;
            rect(g, 0xE8A030, 6 + a, 11, 1, 2);
            rect(g, 0xE8A030, 9 - a, 11, 1, 2);
            oval(g, 0xF4F0E6, 3, 5, 9, 7);
            rect(g, 0xDAD4C2, 1, 4, 3, 4);
            rect(g, 0xD2CCBA, 5, 7, 4, 3);
            int hy = f == 2 ? 4 : 2;
            rect(g, 0xF4F0E6, 10, hy, 4, 5);
            rect(g, 0xD84A3A, 11, hy - 1, 2, 2);
            rect(g, 0xF0A030, 14, hy + 2, 1, 2);
            rect(g, 0xD84A3A, 12, hy + 5, 1, 2);
            dot(g, 0x222222, 12, hy + 1);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage[][] cow() {
        return sheet("cow", 3, f -> {
            BufferedImage im = make(32, 24);
            Graphics2D g = gfx(im);
            int hoof = 0x3A3230;
            int l1 = f == 1 ? 1 : 0, l2 = f == 2 ? 1 : 0;
            rect(g, 0xE8E2D6, 8, 16, 3, 4 - l2);
            rect(g, hoof, 8, 20 - l2 - 1 + 0, 3, 1);
            rect(g, 0xE8E2D6, 21, 16, 3, 4 - l1);
            rect(g, hoof, 21, 20 - l1 - 1, 3, 1);
            rect(g, 0xF4F0E8, 6, 16, 3, 4 - l1);
            rect(g, hoof, 6, 20 - l1 - 1, 3, 1);
            rect(g, 0xF4F0E8, 19, 16, 3, 4 - l2);
            rect(g, hoof, 19, 20 - l2 - 1, 3, 1);
            rect(g, 0xF4F0E8, 4, 6, 20, 11);
            rect(g, 0xE0DACE, 4, 15, 20, 2);
            rect(g, 0x3A3230, 8, 7, 6, 5);
            rect(g, 0x3A3230, 17, 10, 5, 5);
            rect(g, 0x3A3230, 6, 12, 3, 3);
            rect(g, 0xE8A0A0, 13, 17, 4, 2);
            rect(g, 0xF4F0E8, 2, 7, 3, 2);
            rect(g, 0xF4F0E8, 2, 9, 2, 6);
            rect(g, 0x3A3230, 1, 14, 3, 3);
            rect(g, 0xF4F0E8, 22, 4, 8, 10);
            rect(g, 0x3A3230, 22, 4, 3, 4);
            rect(g, 0xEEDDA0, 26, 2, 2, 3);
            rect(g, 0xE8A0A0, 26, 10, 5, 5);
            dot(g, 0x8A4A4A, 28, 12);
            dot(g, 0x8A4A4A, 30, 12);
            dot(g, 0x222222, 26, 7);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage[][] sheep() {
        return sheet("sheep", 3, f -> {
            BufferedImage im = make(24, 20);
            Graphics2D g = gfx(im);
            int dark = 0x4A3F3A;
            int l1 = f == 1 ? 1 : 0, l2 = f == 2 ? 1 : 0;
            rect(g, dark, 6, 13, 2, 4 - l1);
            rect(g, dark, 9, 13, 2, 4 - l2);
            rect(g, dark, 13, 13, 2, 4 - l2);
            rect(g, dark, 16, 13, 2, 4 - l1);
            oval(g, 0xE6E0D0, 3, 5, 17, 11);
            oval(g, 0xF4F0E4, 4, 3, 10, 8);
            oval(g, 0xF4F0E4, 11, 4, 8, 8);
            oval(g, 0xF4F0E4, 2, 8, 8, 8);
            oval(g, 0xFAF7EE, 6, 4, 6, 4);
            rect(g, dark, 18, 6, 5, 6);
            rect(g, dark, 17, 5, 2, 2);
            rect(g, 0xF4F0E4, 17, 4, 4, 2);
            dot(g, 0xF4F0E4, 21, 8);
            g.dispose();
            return outline(im);
        });
    }

    private static final int[][] TREE_PAL = {
            {0xB84A18, 0xD9651E, 0xEA7D22, 0xF5A030, 0xFFC060},
            {0xA83A14, 0xC8501A, 0xDD6A20, 0xEE8A2A, 0xFFAA48},
            {0xC77A14, 0xE09A1E, 0xF0B428, 0xF8CC48, 0xFFE070},
            {0x3F7A2A, 0x5A9A34, 0x78B845, 0x9AD458, 0xB8E870}
    };

    public static final int TREE_W = 48, TREE_H = 50;
    public static final int TREE_KINDS = 5;

    public static final long TREE_SEED = 20261010L;
    private static final Random TREE_RNG = new Random(TREE_SEED);

    public static BufferedImage bigTree(int variant) {
        return switch (Math.floorMod(TREE_RNG.nextInt(), TREE_KINDS) + 1) {
            case 1 -> tree1(variant);
            case 2 -> tree2(variant);
            case 3 -> tree3(variant);
            case 4 -> tree4(variant);
            default -> tree5(variant);
        };
    }

    private static void leaf(Graphics2D g, int c, int x, int y) {
        rect(g, c, x, y, 3, 1);
        rect(g, c, x + 1, y + 1, 1, 1);
    }

    private static void scales(BufferedImage im, Graphics2D g, int[] p,
                               int x0, int y0, int w, int h, int count, long seed) {
        Random r = new Random(seed);
        for (int i = 0; i < count; i++) {
            int x = x0 + r.nextInt(w - 2), y = y0 + r.nextInt(h - 2);
            if ((im.getRGB(x, y) >>> 24) != 255 || (im.getRGB(x + 2, y) >>> 24) != 255
                    || (im.getRGB(x + 1, y + 1) >>> 24) != 255) continue;
            double t = ((x - x0) / (double) w + (y - y0) / (double) h) / 2;
            int c = t < 0.3 ? (r.nextBoolean() ? p[4] : p[3])
                  : t < 0.6 ? (r.nextBoolean() ? p[3] : p[2])
                  :           (r.nextBoolean() ? p[2] : p[1]);
            leaf(g, c, x, y);
            if (y + 2 < im.getHeight() && (im.getRGB(x + 1, y + 2) >>> 24) == 255) dot(g, p[0], x + 1, y + 2);
        }
    }

    private static void bumps(Graphics2D g, int light, int dark, int cx, int cy, int rx, int ry,
                             int n, int r) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + 0.1;
            int c = Math.cos(a) + Math.sin(a) < 0 ? light : dark;
            int x = cx + (int) Math.round(Math.cos(a) * (rx - r + 1));
            int y = cy + (int) Math.round(Math.sin(a) * (ry - r + 1));
            oval(g, c, x - r, y - r, 2 * r + 1, 2 * r + 1);
        }
    }

    private static void smoothEdge(BufferedImage im) {
        int w = im.getWidth(), h = im.getHeight();
        int[] k = {1, 4, 6, 4, 1};
        int[][] out = new int[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int sum = 0;
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        int xx = x + dx, yy = y + dy;
                        if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue;
                        if ((im.getRGB(xx, yy) >>> 24) == 255) sum += k[dy + 2] * k[dx + 2];
                    }
                }
                if (sum < 128) { out[y][x] = 0; continue; }
                int c = im.getRGB(x, y);
                if ((c >>> 24) != 255) c = nearestSolid(im, x, y);
                out[y][x] = c;
            }
        }
        boolean[][] outside = new boolean[h][w];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++)
            if ((x == 0 || y == 0 || x == w - 1 || y == h - 1) && out[y][x] == 0) { outside[y][x] = true; q.add(new int[]{x, y}); }
        int[][] d4 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : d4) {
                int xx = c[0] + d[0], yy = c[1] + d[1];
                if (xx < 0 || yy < 0 || xx >= w || yy >= h || outside[yy][xx] || out[yy][xx] != 0) continue;
                outside[yy][xx] = true; q.add(new int[]{xx, yy});
            }
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if (out[y][x] == 0 && !outside[y][x]) out[y][x] = nearestSolidIn(out, x, y);
            im.setRGB(x, y, out[y][x]);
        }
    }

    private static int nearestSolidIn(int[][] out, int x, int y) {
        for (int r = 1; r <= 4; r++)
            for (int dy = -r; dy <= r; dy++)
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    int xx = x + dx, yy = y + dy;
                    if (yy < 0 || xx < 0 || yy >= out.length || xx >= out[0].length) continue;
                    if (out[yy][xx] != 0) return out[yy][xx];
                }
        return 0;
    }

    private static int nearestSolid(BufferedImage im, int x, int y) {
        for (int r = 1; r <= 3; r++) {
            int best = 0, bd = Integer.MAX_VALUE;
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    int xx = x + dx, yy = y + dy;
                    if (xx < 0 || yy < 0 || xx >= im.getWidth() || yy >= im.getHeight()) continue;
                    int c = im.getRGB(xx, yy);
                    if ((c >>> 24) != 255) continue;
                    int d = dx * dx + dy * dy;
                    if (d < bd) { bd = d; best = c; }
                }
            }
            if (bd != Integer.MAX_VALUE) return best;
        }
        return 0xFF000000 | im.getRGB(x, y);
    }

    public static BufferedImage tree1(int variant) {
        int v = Math.floorMod(variant, TREE_PAL.length);
        return cached("tree1_" + v, () -> {
            int[] p = TREE_PAL[v];
            BufferedImage im = make(TREE_W, TREE_H);
            Graphics2D g = gfx(im);
            poly(g, 0x6B3F22, 15, 46, 20, 34, 28, 34, 33, 46);
            poly(g, 0x4E2C16, 26, 34, 28, 34, 33, 46, 26, 46);
            rect(g, 0x8A5A34, 21, 36, 1, 8);
            oval(g, p[0], 5, 4, 38, 32);
            bumps(g, p[1], p[0], 24, 20, 19, 16, 18, 3);
            oval(g, p[1], 6, 4, 34, 27);
            bumps(g, p[2], p[1], 22, 18, 15, 12, 14, 3);
            oval(g, p[2], 9, 6, 26, 18);
            bumps(g, p[3], p[2], 21, 16, 10, 8, 14, 2);
            oval(g, p[3], 12, 8, 13, 7);
            scales(im, g, p, 3, 2, 42, 36, 150, 1000 + v);
            g.dispose();
            smoothEdge(im);
            return withShadow(outline(im), 36, 7, 0);
        });
    }

    public static BufferedImage tree2(int variant) {
        int v = Math.floorMod(variant, TREE_PAL.length);
        return cached("tree2_" + v, () -> {
            int[] p = TREE_PAL[v];
            BufferedImage im = make(TREE_W, TREE_H);
            Graphics2D g = gfx(im);
            poly(g, 0x6B3F22, 17, 46, 21, 36, 27, 36, 31, 46);
            poly(g, 0x4E2C16, 25, 36, 27, 36, 31, 46, 25, 46);
            rect(g, 0x8A5A34, 21, 38, 1, 6);
            oval(g, p[0], 10, 3, 28, 36);
            bumps(g, p[1], p[0], 24, 21, 14, 18, 24, 2);
            oval(g, p[1], 10, 3, 25, 31);
            bumps(g, p[2], p[1], 22, 19, 11, 15, 20, 2);
            oval(g, p[2], 12, 5, 17, 21);
            bumps(g, p[3], p[2], 21, 16, 7, 10, 14, 2);
            oval(g, p[3], 14, 7, 8, 10);
            scales(im, g, p, 8, 1, 32, 40, 150, 2000 + v);
            g.dispose();
            smoothEdge(im);
            return withShadow(outline(im), 26, 7, 0);
        });
    }

    public static BufferedImage tree3(int variant) {
        int v = Math.floorMod(variant, TREE_PAL.length);
        return cached("tree3_" + v, () -> {
            int[] p = TREE_PAL[v];
            BufferedImage im = make(TREE_W, TREE_H);
            Graphics2D g = gfx(im);
            rect(g, 0x6B3F22, 20, 36, 9, 10);
            rect(g, 0x4E2C16, 26, 36, 3, 10);
            poly(g, 0x6B3F22, 16, 46, 20, 41, 29, 41, 33, 46);
            int[][] tiers = {{4, 19, 40, 20}, {9, 11, 30, 19}, {14, 3, 20, 16}};
            for (int[] t : tiers) {
                int x = t[0], y = t[1], w = t[2], h = t[3];
                oval(g, p[0], x, y, w, h);
                bumps(g, p[1], p[0], x + w / 2, y + h / 2, w / 2, h / 2, w * 2 / 3, 2);
                oval(g, p[1], x + 1, y, w - 2, h - 4);
                oval(g, p[2], x + 4, y + 1, w - 10, h - 9);
                oval(g, p[3], x + 7, y + 2, w / 2 - 3, h / 3);
                scales(im, g, p, x, y, w, h, w * h / 8, 3000 + v * 10 + y);
                if (y == 19) {
                    int[][] fl = {{10, 31}, {16, 34}, {31, 33}, {38, 30}, {24, 35}};
                    for (int[] f : fl) {
                        rect(g, p[4], f[0], f[1], 2, 1);
                        rect(g, p[3], f[0], f[1] + 1, 2, 1);
                    }
                }
            }
            g.dispose();
            smoothEdge(im);
            return withShadow(outline(im), 40, 7, 0);
        });
    }

  public static BufferedImage tree4(int variant) {
        int v = Math.floorMod(variant, TREE_PAL.length);
        return cached("tree4_" + v, () -> {
            int[] p = TREE_PAL[v];
            BufferedImage im = make(TREE_W, TREE_H);
            Graphics2D g = gfx(im);
            poly(g, 0x6B3F22, 16, 46, 21, 40, 28, 40, 33, 46);
            for (int y = 44; y >= 15; y--) {
                double t = (44 - y) / 29.0;
                int w = 7 - (int) (t * 2);
                int x = 24 + (int) Math.round(Math.sin(t * Math.PI * 1.6) * 2) - w / 2;
                rect(g, 0x6B3F22, x, y, w, 1);
                rect(g, 0x4E2C16, x + w - 2, y, 2, 1);
            }
            rect(g, 0x4E2C16, 29, 42, 4, 4);
            poly(g, 0x6B3F22, 20, 28, 9, 20, 12, 17, 22, 24);
            poly(g, 0x5A3419, 25, 28, 36, 18, 39, 20, 27, 32);
            poly(g, 0x6B3F22, 21, 36, 14, 29, 17, 27, 23, 33);
            poly(g, 0x5A3419, 27, 36, 34, 29, 36, 31, 28, 38);
            int[][] cl = {{25, 10, 11, 7}, {12, 15, 8, 7}, {36, 14, 8, 7}, {24, 20, 9, 7},
                          {14, 27, 8, 6}, {34, 27, 8, 6}, {24, 28, 10, 6}};
            for (int[] c : cl) {
                int cx = c[0], cy = c[1], rx = c[2], ry = c[3];
                oval(g, p[0], cx - rx, cy - ry, 2 * rx, 2 * ry);
                bumps(g, p[1], p[0], cx, cy, rx, ry, 14, 2);
                oval(g, p[1], cx - rx, cy - ry, 2 * rx - 2, 2 * ry - 2);
                oval(g, p[2], cx - rx + 2, cy - ry + 1, 2 * rx - 8, ry);
                oval(g, p[3], cx - rx + 4, cy - ry + 2, rx, Math.max(2, ry / 2));
                scales(im, g, p, cx - rx, cy - ry, 2 * rx, 2 * ry, rx * ry / 3, 4000 + v * 10 + cx);
            }
            g.dispose();
            smoothEdge(im);
            return withShadow(outline(im), 30, 7, 0);
        });
    }

     public static BufferedImage tree5(int variant) {
        int v = Math.floorMod(variant, TREE_PAL.length);
        return cached("tree5_" + v, () -> {
            int[] p = TREE_PAL[v];
            BufferedImage im = make(TREE_W, TREE_H);
            Graphics2D g = gfx(im);
            int[][] lumps = {{15, 34, 12, 10}, {31, 35, 11, 9}, {23, 29, 12, 10}};
            for (int[] c : lumps) {
                int cx = c[0], cy = c[1], rx = c[2], ry = c[3];
                oval(g, p[0], cx - rx, cy - ry, 2 * rx, 2 * ry);
                oval(g, p[1], cx - rx, cy - ry, 2 * rx - 2, 2 * ry - 3);
                oval(g, p[2], cx - rx + 2, cy - ry + 1, 2 * rx - 7, ry);
                oval(g, p[3], cx - rx + 4, cy - ry + 2, rx, Math.max(2, ry / 2));
                scales(im, g, p, cx - rx, cy - ry, 2 * rx, 2 * ry, rx * ry / 3, 3000 + v * 10 + cx);
            }
            int[] berry = {0xE8573A, 0xF2B134, 0xE46FA8};
            int bc = berry[v % berry.length];
            int[][] bs = {{10, 30}, {19, 36}, {27, 30}, {34, 36}, {22, 24}, {14, 40}, {38, 40}};
            for (int[] b : bs) {
                if ((im.getRGB(b[0], b[1]) >>> 24) != 255) continue;
                rect(g, bc, b[0], b[1], 2, 2);
                dot(g, 0xFFE9C0, b[0], b[1]);
            }
            g.dispose();
            smoothEdge(im);
            return withShadow(outline(im), 36, 7, 0);
        });
    }

    public static BufferedImage fruitTree(CropType t, int stage) {
        return cached("fruit" + t + stage, () -> {
            boolean apple = t == CropType.APPLE;
            int c1 = apple ? 0x4E8F2B : 0x347A36, c2 = apple ? 0x69AE38 : 0x4A9944, c3 = apple ? 0x8CCB4F : 0x6BB85A;
            int fruit = apple ? 0xD8342A : 0xF28A1E;
            if (stage == 0) {
                BufferedImage im = make(14, 14);
                Graphics2D g = gfx(im);
                rect(g, 0x7A4A28, 6, 7, 2, 5);
                oval(g, c2, 2, 4, 5, 4);
                oval(g, c3, 7, 3, 5, 4);
                g.dispose();
                return withShadow(outline(im), 8, 3, 0);
            }
            if (stage == 1) {
                BufferedImage im = make(24, 28);
                Graphics2D g = gfx(im);
                rect(g, 0x7A4A28, 10, 14, 4, 10);
                oval(g, c1, 3, 3, 18, 16);
                oval(g, c2, 5, 2, 14, 11);
                oval(g, c3, 8, 4, 6, 4);
                g.dispose();
                return withShadow(outline(im), 14, 4, 0);
            }
            BufferedImage im = make(36, 42);
            Graphics2D g = gfx(im);
            rect(g, 0x7A4A28, 15, 26, 6, 12);
            rect(g, 0x5E3A20, 15, 26, 2, 12);
            rect(g, 0x7A4A28, 13, 36, 10, 2);
            oval(g, c1, 3, 4, 30, 26);
            oval(g, c2, 5, 2, 26, 20);
            oval(g, c3, 9, 4, 14, 8);
            Random r = new Random(t.ordinal() * 31L + 7);
            for (int i = 0; i < 40; i++) {
                int x = 4 + r.nextInt(28), y = 4 + r.nextInt(24);
                if ((im.getRGB(x, y) >>> 24) == 255) dot(g, r.nextBoolean() ? c3 : c1, x, y);
            }
            if (stage == 3) {
                int[][] pts = {{8, 12}, {15, 7}, {23, 12}, {12, 19}, {20, 19}, {27, 20}, {6, 21}, {17, 13}};
                for (int[] q : pts) {
                    oval(g, fruit, q[0], q[1], 4, 4);
                    dot(g, 0xFFFFFF, q[0] + 1, q[1] + 1);
                }
            }
            g.dispose();
            return withShadow(outline(im), 26, 6, 0);
        });
    }

    public static BufferedImage crop(CropType t, int stage) {
        return cached("crop" + t + stage, () -> {
            BufferedImage im = make(16, 16);
            Graphics2D g = gfx(im);
            int leaf = 0x5FAF3A, leafL = 0x8AD04E, leafD = 0x3E8A2E;
            if (stage == 0) {
                oval(g, 0x6E4320, 5, 11, 6, 3);
                dot(g, leafL, 7, 10);
                dot(g, leaf, 8, 10);
            } else if (stage == 1) {
                rect(g, leaf, 7, 8, 1, 5);
                rect(g, leafL, 4, 8, 3, 1);
                rect(g, leaf, 8, 7, 3, 1);
                dot(g, leafD, 4, 9);
            } else {
                switch (t) {
                    case WHEAT:
                        for (int x : new int[]{4, 7, 10}) {
                            rect(g, stage == 3 ? 0xD8B030 : leaf, x, 5, 1, 8);
                            if (stage == 3) {
                                rect(g, 0xF0CC48, x - 1, 2, 3, 4);
                                dot(g, 0xB88E20, x, 3);
                                dot(g, 0xB88E20, x, 5);
                            } else {
                                rect(g, leafL, x - 1, 4, 3, 2);
                            }
                        }
                        break;
                    case CARROT:
                        for (int i = 0; i < 5; i++) rect(g, i % 2 == 0 ? leaf : leafL, 4 + i * 2, 4 + Math.abs(i - 2), 1, 7 - Math.abs(i - 2));
                        rect(g, leafD, 7, 8, 2, 4);
                        if (stage == 3) {
                            oval(g, 0xEE7A1E, 5, 10, 6, 3);
                            rect(g, 0xC85E10, 6, 12, 4, 1);
                        }
                        break;
                    case TOMATO:
                        oval(g, leafD, 3, 4, 10, 9);
                        oval(g, leaf, 3, 3, 9, 8);
                        oval(g, leafL, 5, 3, 4, 3);
                        rect(g, 0x9A7A4A, 2, 2, 1, 11);
                        if (stage == 3) {
                            for (int[] q : new int[][]{{4, 6}, {8, 8}, {10, 5}, {6, 10}}) {
                                oval(g, 0xD8342A, q[0], q[1], 3, 3);
                                dot(g, 0xFF9A8A, q[0], q[1]);
                            }
                        }
                        break;
                    default:
                        oval(g, leaf, 1, 6, 6, 4);
                        oval(g, leaf, 10, 5, 5, 4);
                        rect(g, leafD, 6, 6, 1, 3);
                        if (stage == 3) {
                            oval(g, 0xE0801C, 3, 6, 11, 8);
                            rect(g, 0xB8600C, 6, 6, 1, 8);
                            rect(g, 0xB8600C, 10, 7, 1, 6);
                            rect(g, 0xF5A040, 4, 7, 2, 2);
                            rect(g, 0x5E8A2A, 8, 3, 2, 3);
                        } else {
                            oval(g, 0x7BA83A, 5, 9, 6, 5);
                        }
                }
            }
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage toolIcon(Tool t) {
        return cached("tool" + t, () -> {
            BufferedImage im = make(12, 12);
            Graphics2D g = gfx(im);
            switch (t) {
                case HOE:
                    for (int i = 0; i < 8; i++) dot(g, 0xA8763E, 2 + i, 9 - i);
                    for (int i = 0; i < 7; i++) dot(g, 0xC89658, 3 + i, 9 - i);
                    rect(g, 0xC8CCD6, 8, 1, 3, 2);
                    rect(g, 0xC8CCD6, 9, 1, 2, 4);
                    rect(g, 0x8E92A0, 10, 3, 1, 2);
                    break;
                case WATER:
                    rect(g, 0x7A9CC6, 2, 5, 7, 5);
                    rect(g, 0x9CBCE0, 2, 5, 7, 1);
                    rect(g, 0x5A7CA6, 2, 9, 7, 1);
                    dot(g, 0x7A9CC6, 9, 5);
                    dot(g, 0x7A9CC6, 10, 4);
                    dot(g, 0x7A9CC6, 10, 3);
                    rect(g, 0x5A7CA6, 1, 6, 1, 3);
                    rect(g, 0x5A7CA6, 3, 3, 4, 1);
                    dot(g, 0x8FD0FF, 11, 6);
                    dot(g, 0x8FD0FF, 11, 8);
                    break;
                case HAND:
                    rect(g, 0xF0C8A0, 3, 5, 6, 5);
                    rect(g, 0xF0C8A0, 3, 3, 1, 3);
                    rect(g, 0xF0C8A0, 5, 2, 1, 4);
                    rect(g, 0xF0C8A0, 7, 3, 1, 3);
                    rect(g, 0xF0C8A0, 9, 6, 2, 2);
                    rect(g, 0xD8A878, 3, 9, 6, 1);
                    break;
                default:
                    return seedIcon(CropType.WHEAT);
            }
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage seedIcon(CropType t) {
        return cached("seed" + t, () -> {
            BufferedImage im = make(12, 12);
            Graphics2D g = gfx(im);
            if (t.tree) {
                rect(g, 0xB5602F, 3, 8, 6, 3);
                rect(g, 0x8A4420, 3, 8, 6, 1);
                rect(g, 0x5FAF3A, 6, 5, 1, 4);
                oval(g, 0x78B845, 3, 2, 4, 4);
                oval(g, 0x8CCB4F, 6, 3, 4, 3);
                dot(g, t.color, 4, 3);
            } else {
                rect(g, 0xD8B878, 3, 4, 6, 7);
                rect(g, 0xE8CC8C, 4, 2, 4, 3);
                rect(g, 0x8A6A3A, 3, 4, 6, 1);
                rect(g, t.color, 5, 6, 2, 3);
            }
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage productIcon(Product p) {
        if (p.isFish()) return FishingSprites.fishIcon(p);
        return cached("prod" + p, () -> {
            BufferedImage im = make(12, 12);
            Graphics2D g = gfx(im);
            switch (p) {
                case WHEAT:
                    for (int x : new int[]{3, 6, 9}) {
                        rect(g, 0xC8A030, x, 4, 1, 7);
                        rect(g, 0xF0CC48, x - 1, 1, 3, 4);
                        dot(g, 0xB88E20, x, 2);
                    }
                    break;
                case CARROT:
                    poly(g, 0xEE7A1E, 3, 4, 9, 4, 6, 11);
                    rect(g, 0xC85E10, 5, 6, 2, 1);
                    rect(g, 0x5FAF3A, 4, 1, 1, 3);
                    rect(g, 0x8AD04E, 6, 0, 1, 4);
                    rect(g, 0x5FAF3A, 8, 1, 1, 3);
                    break;
                case TOMATO:
                    oval(g, 0xD8342A, 2, 3, 8, 8);
                    rect(g, 0x5FAF3A, 4, 2, 4, 2);
                    dot(g, 0xFF9A8A, 4, 5);
                    break;
                case PUMPKIN:
                    oval(g, 0xE0801C, 1, 3, 10, 8);
                    rect(g, 0xB8600C, 5, 3, 1, 8);
                    rect(g, 0x5E8A2A, 5, 1, 2, 2);
                    dot(g, 0xF5A040, 3, 5);
                    break;
                case APPLE:
                    oval(g, 0xD8342A, 2, 3, 8, 8);
                    rect(g, 0x7A4A28, 6, 1, 1, 3);
                    rect(g, 0x5FAF3A, 7, 1, 3, 2);
                    dot(g, 0xFF9A8A, 4, 5);
                    break;
                case ORANGE:
                    oval(g, 0xF28A1E, 2, 3, 8, 8);
                    rect(g, 0x5FAF3A, 5, 1, 3, 2);
                    dot(g, 0xFFC060, 4, 5);
                    break;
                case EGG:
                    oval(g, 0xF4F0E6, 3, 2, 6, 9);
                    dot(g, 0xFFFFFF, 4, 4);
                    rect(g, 0xD8D2C0, 5, 9, 3, 1);
                    break;
                case MILK:
                    rect(g, 0xF4F4F4, 3, 4, 6, 7);
                    rect(g, 0xF4F4F4, 4, 2, 4, 3);
                    rect(g, 0x5A8AD0, 4, 1, 4, 2);
                    rect(g, 0x9CC0F0, 3, 7, 6, 2);
                    break;
                default:
                    oval(g, 0xEEE8DA, 1, 3, 6, 6);
                    oval(g, 0xF8F4EA, 4, 2, 6, 6);
                    oval(g, 0xE0DACA, 3, 6, 7, 5);
            }
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage bagIcon() {
        return cached("bag", () -> {
            BufferedImage im = make(12, 12);
            Graphics2D g = gfx(im);
            rect(g, 0x6E4322, 4, 0, 4, 1);
            dot(g, 0x6E4322, 3, 1);
            dot(g, 0x6E4322, 8, 1);
            dot(g, 0x6E4322, 3, 2);
            dot(g, 0x6E4322, 8, 2);
            rect(g, 0x8A5230, 1, 4, 10, 6);
            rect(g, 0x8A5230, 2, 10, 8, 1);
            rect(g, 0xA8693A, 2, 9, 3, 2);
            rect(g, 0xA8693A, 7, 9, 3, 2);
            rect(g, 0xD8A66A, 2, 9, 3, 1);
            rect(g, 0xD8A66A, 7, 9, 3, 1);
            rect(g, 0xC98A4E, 2, 3, 8, 1);
            rect(g, 0xC98A4E, 1, 4, 10, 3);
            rect(g, 0xE2AE72, 2, 3, 8, 1);
            rect(g, 0x7A4A26, 2, 7, 8, 1);
            rect(g, 0x7A4A26, 4, 8, 4, 1);
            rect(g, 0xF2C230, 5, 6, 2, 3);
            dot(g, 0xFFE880, 5, 6);
            dot(g, 0xD89A18, 6, 8);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage coinIcon() {
        return cached("coin", () -> {
            BufferedImage im = make(12, 12);
            Graphics2D g = gfx(im);
            oval(g, 0xF2C230, 1, 1, 10, 10);
            oval(g, 0xD89A18, 3, 3, 6, 6);
            oval(g, 0xF8DC60, 4, 4, 4, 4);
            dot(g, 0xFFFFFF, 3, 2);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage feedIcon() {
        return cached("feed", () -> {
            BufferedImage im = make(12, 12);
            Graphics2D g = gfx(im);
            rect(g, 0xD8B840, 2, 3, 8, 8);
            for (int x = 2; x < 10; x += 2) rect(g, 0xF0D060, x, 3, 1, 8);
            rect(g, 0x8A5A2A, 2, 6, 8, 2);
            g.dispose();
            return outline(im);
        });
    }

    public static BufferedImage bubble() {
        return cached("bubble", () -> {
            BufferedImage im = make(18, 19);
            Graphics2D g = gfx(im);
            oval(g, 0xFFFFFF, 2, 1, 14, 14);
            poly(g, 0xFFFFFF, 7, 14, 11, 14, 9, 17);
            g.dispose();
            return outline(im, 0x8A7A5A);
        });
    }

    public static BufferedImage exclaimBubble() {
        return cached("exclaim", () -> {
            BufferedImage im = new BufferedImage(18, 19, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            g.drawImage(bubble(), 0, 0, null);
            rect(g, 0x2FB58A, 8, 4, 2, 6);
            rect(g, 0x2FB58A, 8, 11, 2, 2);
            g.dispose();
            return im;
        });
    }
}
