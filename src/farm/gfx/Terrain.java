package farm.gfx;

import farm.world.TileType;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

import static farm.gfx.Sprites.dot;
import static farm.gfx.Sprites.rect;

// nền đất
public final class Terrain {
    private Terrain() {}

    static final int GRASS = 0x9BB73A, GRASS_D = 0x759628, GRASS_L = 0xBACF50;
    static final int PATH = 0xDECE78, PATH_D = 0xC8B464, PATH_L = 0xEBDD96;
    static final int HAY = 0xF0BE32, HAY_D = 0xD09A1C, HAY_L = 0xF8D868;
    static final int WATER = 0x4F9FD0, WATER_D = 0x3B82B8, WATER_L = 0x7EC4E8, SAND = 0xDCCB8A;

    public static BufferedImage render(TileType[][] t, boolean[][] noDecor, long seed) {
        int w = t.length, h = t[0].length;
        BufferedImage im = new BufferedImage(w * 16, h * 16, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                Random r = new Random(seed ^ (x * 73856093L) ^ (y * 19349663L));
                int ox = x * 16, oy = y * 16;
                switch (t[x][y]) {
                    case PATH: path(g, t, x, y, ox, oy, r); break;
                    case HAY: hay(g, t, x, y, ox, oy, r); break;
                    case WATER: water(g, t, x, y, ox, oy, r); break;
                    default: grass(g, ox, oy, r, !noDecor[x][y]);
                }
            }
        }
        g.dispose();
        return im;
    }

    private static TileType at(TileType[][] t, int x, int y) {
        if (x < 0 || y < 0 || x >= t.length || y >= t[0].length) return TileType.GRASS;
        return t[x][y];
    }

    private static void grass(Graphics2D g, int ox, int oy, Random r, boolean decor) {
        rect(g, GRASS, ox, oy, 16, 16);
        for (int i = 0; i < 7; i++) dot(g, r.nextBoolean() ? GRASS_L : GRASS_D, ox + r.nextInt(16), oy + r.nextInt(16));
        for (int i = 0; i < 2; i++) {
            int x = ox + 2 + r.nextInt(12), y = oy + 3 + r.nextInt(11);
            dot(g, GRASS_D, x, y);
            dot(g, GRASS_D, x - 1, y - 1);
            dot(g, GRASS_D, x + 1, y - 1);
            dot(g, GRASS_L, x, y - 1);
        }
        if (decor && r.nextInt(100) < 6) {
            int x = ox + 2 + r.nextInt(12), y = oy + 2 + r.nextInt(12);
            int[] cols = {0xFFFFFF, 0xF4A0C0, 0xF8E060, 0x9CC8F0, 0xF08A50};
            int c = cols[r.nextInt(cols.length)];
            dot(g, c, x, y);
            dot(g, c, x + 1, y);
            dot(g, c, x, y + 1);
            dot(g, 0xF8E060, x + 1, y + 1);
            dot(g, GRASS_D, x, y + 2);
        }
    }

    private static void ragged(Graphics2D g, TileType[][] t, int x, int y, int ox, int oy, Random r, TileType same, int[] cols) {
        boolean up = at(t, x, y - 1) != same, dn = at(t, x, y + 1) != same;
        boolean lf = at(t, x - 1, y) != same, rt = at(t, x + 1, y) != same;
        for (int i = 0; i < 16; i++) {
            if (up) { int d = r.nextInt(3); if (d > 0) rect(g, cols[r.nextInt(cols.length)], ox + i, oy, 1, d); }
            if (dn) { int d = r.nextInt(3); if (d > 0) rect(g, cols[r.nextInt(cols.length)], ox + i, oy + 16 - d, 1, d); }
            if (lf) { int d = r.nextInt(3); if (d > 0) rect(g, cols[r.nextInt(cols.length)], ox, oy + i, d, 1); }
            if (rt) { int d = r.nextInt(3); if (d > 0) rect(g, cols[r.nextInt(cols.length)], ox + 16 - d, oy + i, d, 1); }
        }
    }

    private static void path(Graphics2D g, TileType[][] t, int x, int y, int ox, int oy, Random r) {
        rect(g, PATH, ox, oy, 16, 16);
        for (int i = 0; i < 9; i++) dot(g, r.nextBoolean() ? PATH_L : PATH_D, ox + r.nextInt(16), oy + r.nextInt(16));
        for (int i = 0; i < 2; i++) rect(g, PATH_D, ox + r.nextInt(14), oy + r.nextInt(16), 2, 1);
        ragged(g, t, x, y, ox, oy, r, TileType.PATH, new int[]{GRASS, GRASS, GRASS_D, GRASS_L});
    }

    private static void hay(Graphics2D g, TileType[][] t, int x, int y, int ox, int oy, Random r) {
        rect(g, HAY, ox, oy, 16, 16);
        for (int i = 0; i < 16; i++) {
            int px = ox + r.nextInt(15), py = oy + r.nextInt(13);
            rect(g, HAY_D, px, py, 1, 3);
            rect(g, HAY_L, px + 1, py, 1, 2);
        }
        ragged(g, t, x, y, ox, oy, r, TileType.HAY, new int[]{GRASS, GRASS_D, HAY_D});
    }

    private static void water(Graphics2D g, TileType[][] t, int x, int y, int ox, int oy, Random r) {
        rect(g, WATER, ox, oy, 16, 16);
        for (int i = 0; i < 4; i++) rect(g, WATER_D, ox + r.nextInt(12), oy + r.nextInt(16), 4, 1);
        ragged(g, t, x, y, ox, oy, r, TileType.WATER, new int[]{SAND, SAND, WATER_L});
    }

    public static void animateWater(Graphics2D g, TileType[][] t, int x0, int y0, int x1, int y1, double time) {
        for (int x = Math.max(0, x0); x <= Math.min(t.length - 1, x1); x++) {
            for (int y = Math.max(0, y0); y <= Math.min(t[0].length - 1, y1); y++) {
                if (t[x][y] != TileType.WATER) continue;
                int phase = (int) (time * 1.6 + (x * 7 + y * 13) % 5);
                if ((phase + x + y) % 3 == 0) {
                    rect(g, WATER_L, x * 16 + 3 + (phase % 3) * 3, y * 16 + 5 + (phase % 2) * 5, 4, 1);
                }
                if ((phase + x * 3 + y) % 4 == 0) {
                    rect(g, 0xD8F0FF, x * 16 + 9 - (phase % 3) * 2, y * 16 + 11, 2, 1);
                }
            }
        }
    }
}
