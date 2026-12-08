package farm.gfx;

import farm.core.Const;
import farm.ui.Ui;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Hiệu ứng
public class Particles {
    private static final class P {
        double x, y, vx, vy, life, max, grav;
        int rgb, size;
    }

    private static final class FloatText {
        double x, y, life;
        String text;
        int rgb;
    }

    private static final int[] LEAF_COLORS = {0xE8761E, 0xF5A030, 0xC9561A, 0xF8CC48};

    private final Random rnd = new Random();
    private final List<P> ps = new ArrayList<>();
    private final List<FloatText> texts = new ArrayList<>();
    private final double[][] leaves = new double[24][5];  
    private final double[][] flies = new double[16][5];    
    private final double[][] rain = new double[120][3];   
    private boolean init;
    private double t;

    public void burst(double x, double y, int rgb, int n) {
        for (int i = 0; i < n; i++) {
            P p = new P();
            p.x = x;
            p.y = y;
            double a = rnd.nextDouble() * Math.PI * 2, s = 15 + rnd.nextDouble() * 35;
            p.vx = Math.cos(a) * s;
            p.vy = Math.sin(a) * s - 25;
            p.grav = 120;
            p.max = p.life = 0.35 + rnd.nextDouble() * 0.4;
            p.rgb = rgb;
            p.size = rnd.nextInt(2) + 1;
            ps.add(p);
        }
    }

    public void sparkle(double x, double y, int rgb, int n) {
        burst(x, y, rgb, n);
        for (P p : ps) if (p.life == p.max) p.grav = -10;
    }

    public void text(double x, double y, String s, int rgb) {
        FloatText f = new FloatText();
        f.x = x;
        f.y = y;
        f.life = 1.3;
        f.text = s;
        f.rgb = rgb;
        texts.add(f);
    }

    public void update(double dt) {
        t += dt;
        for (int i = ps.size() - 1; i >= 0; i--) {
            P p = ps.get(i);
            p.life -= dt;
            if (p.life <= 0) { ps.remove(i); continue; }
            p.vy += p.grav * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
        }
        for (int i = texts.size() - 1; i >= 0; i--) {
            FloatText f = texts.get(i);
            f.life -= dt;
            f.y -= 10 * dt;
            if (f.life <= 0) texts.remove(i);
        }
    }

    public void updateAmbient(double dt, int camX, int camY, boolean rainy) {
        if (!init) {
            init = true;
            for (double[] l : leaves) respawnLeaf(l, camX, camY, true);
            for (double[] f : flies) respawnFly(f, camX, camY);
            for (double[] r : rain) { r[0] = rnd.nextDouble() * Const.VIEW_W; r[1] = rnd.nextDouble() * Const.VIEW_H; r[2] = 180 + rnd.nextDouble() * 80; }
        }
        for (double[] l : leaves) {
            l[0] += (l[2] + Math.sin(t * 2 + l[4]) * 10) * dt;
            l[1] += l[3] * dt;
            if (l[1] > camY + Const.VIEW_H + 8 || l[0] > camX + Const.VIEW_W + 20 || l[0] < camX - 30 || l[1] < camY - 80)
                respawnLeaf(l, camX, camY, false);
        }
        for (double[] f : flies) {
            f[3] += (rnd.nextDouble() - 0.5) * 4 * dt;
            f[0] += Math.cos(f[3]) * f[4] * dt;
            f[1] += Math.sin(f[3]) * f[4] * dt;
            if (f[0] < camX - 10 || f[0] > camX + Const.VIEW_W + 10 || f[1] < camY - 10 || f[1] > camY + Const.VIEW_H + 10)
                respawnFly(f, camX, camY);
        }
        if (rainy) {
            for (double[] r : rain) {
                r[1] += r[2] * dt;
                r[0] -= r[2] * 0.12 * dt;
                if (r[1] > Const.VIEW_H) { r[1] = -6; r[0] = rnd.nextDouble() * (Const.VIEW_W + 30); }
                if (r[0] < 0) r[0] += Const.VIEW_W;
            }
        }
    }

    private void respawnLeaf(double[] l, int camX, int camY, boolean anywhere) {
        l[0] = camX + rnd.nextDouble() * Const.VIEW_W;
        l[1] = anywhere ? camY + rnd.nextDouble() * Const.VIEW_H : camY - rnd.nextDouble() * 60;
        l[2] = 4 + rnd.nextDouble() * 10;
        l[3] = 10 + rnd.nextDouble() * 12;
        l[4] = rnd.nextDouble() * 6;
    }

    private void respawnFly(double[] f, int camX, int camY) {
        f[0] = camX + rnd.nextDouble() * Const.VIEW_W;
        f[1] = camY + rnd.nextDouble() * Const.VIEW_H;
        f[2] = rnd.nextDouble() * 6;
        f[3] = rnd.nextDouble() * 6.28;
        f[4] = 4 + rnd.nextDouble() * 6;
    }

    public void renderWorld(Graphics2D g) {
        for (P p : ps) {
            float a = (float) Math.max(0, Math.min(1, p.life / p.max * 1.5));
            g.setColor(new Color(((int) (a * 255) << 24) | p.rgb, true));
            g.fillRect((int) p.x, (int) p.y, p.size, p.size);
        }
    }

    public void renderLeaves(Graphics2D g) {
        for (int i = 0; i < leaves.length; i++) {
            double[] l = leaves[i];
            g.setColor(new Color(LEAF_COLORS[i % LEAF_COLORS.length]));
            g.fillRect((int) l[0], (int) l[1], 2, 2);
            g.setColor(new Color(0x3B2314 | 0x66000000, true));
            g.fillRect((int) l[0] + 1, (int) l[1] + 2, 1, 1);
        }
    }

    public void renderFireflies(Graphics2D g, double strength) {
        for (double[] f : flies) {
            double blink = 0.5 + 0.5 * Math.sin(t * 3 + f[2]);
            int a = (int) (strength * blink * 255);
            if (a < 8) continue;
            g.setColor(new Color(255, 240, 120, Math.min(60, a / 4)));
            g.fillOval((int) f[0] - 3, (int) f[1] - 3, 7, 7);
            g.setColor(new Color(255, 250, 150, Math.min(255, a)));
            g.fillRect((int) f[0], (int) f[1], 2, 2);
        }
    }

    public void renderRain(Graphics2D g) {
        g.setColor(new Color(190, 215, 245, 150));
        for (double[] r : rain) g.fillRect((int) r[0], (int) r[1], 1, 4);
    }

    public void renderTexts(Graphics2D g, int camX, int camY) {
        g.setFont(Ui.font(20));
        for (FloatText f : texts) {
            float a = (float) Math.max(0, Math.min(1, f.life / 0.5));
            int x = (int) ((f.x - camX) * Const.UI_SCALE), y = (int) ((f.y - camY) * Const.UI_SCALE);
            int w = g.getFontMetrics().stringWidth(f.text);
            g.setColor(new Color(0, 0, 0, (int) (140 * a)));
            g.drawString(f.text, x - w / 2 + 2, y + 2);
            g.setColor(new Color(((int) (a * 255) << 24) | f.rgb, true));
            g.drawString(f.text, x - w / 2, y);
        }
    }
}
