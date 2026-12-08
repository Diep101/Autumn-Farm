package farm.core;

import farm.audio.Sfx;
import farm.gfx.Sprites;
import farm.item.Product;
import farm.item.Rod;
import farm.ui.Ui;

import java.awt.*;
import java.util.Random;

public final class Fishing {
    private enum Phase { WAIT, BITE, RESULT }

    private final Random rnd = new Random();
    private Phase phase = Phase.WAIT;
    private Rod rod;
    private double t, wait, window, bx, by;
    private double pos;
    private boolean sweet;
    private Product caught;

    public void start(Game g) {
        rod = Rod.of(g.inv.rod());
        g.inv.useBait();
        g.inv.useCast();
        g.player.facing = Direction.DOWN;
        g.player.moving = false;
        wait = rod.waitMin + rnd.nextDouble() * (rod.waitMax - rod.waitMin);
        window = rod.window;
        bx = Math.max(38 * 16 + 8, Math.min(41 * 16 - 8, g.player.x)) + rnd.nextInt(13) - 6;
        by = 20 * 16 + 4 + rnd.nextInt(10);
        phase = Phase.WAIT;
        t = 0;
        pos = 0;
        sweet = false;
        caught = null;
        Sfx.fishBite();
        g.particles.sparkle(bx, by, 0xFFFFFF, 8);
        g.state = Game.State.FISHING;
    }

    public void update(Game g, double dt) {
        t += dt;
        switch (phase) {
            case WAIT:
                if (g.input.cancel()) {
                    g.inv.refundCast();
                    g.inv.addBait(1);
                    g.state = Game.State.PLAY;
                    g.hud.toast("Bạn thu dây về.");
                } else if (t >= wait) {
                    phase = Phase.BITE;
                    t = 0;
                    Sfx.FishHit();
                    g.particles.sparkle(bx, by, 0xFFFFFF, 10);
                }
                break;
            case BITE:
                pos = barPos();
                if (g.input.confirm() || g.input.clicked()) reel(g);
                else if (t >= 2 * window) {
                    caught = null;
                    phase = Phase.RESULT;
                    t = 0;
                    Sfx.fishEscape();
                }
                break;
            default:
                if ((t > 0.5 && (g.input.confirm() || g.input.clicked())) || t >= 2.6) finish(g);
        }
    }

    private double barPos() {
        double k = (t / window) % 2;
        return k <= 1 ? k : 2 - k;
    }

    private void reel(Game g) {
        sweet = Math.abs(pos - 0.5) <= rod.zone / 2;
        phase = Phase.RESULT;
        t = 0;
        if (rnd.nextDouble() < rod.missChance(pos)) {
            caught = null;
            Sfx.fishEscape();
            return;
        }
        caught = rod.roll(rnd, sweet);
        g.inv.add(caught, 1);
        Sfx.coin();
        g.particles.sparkle(bx, by, sweet ? 0xFFE070 : 0x9CD8FF, 14);
        g.particles.text(g.player.x, g.player.y - 34, "+1 " + caught.label, 0xFFF6E0);
        g.gainXp(Rod.xpFor(caught));
    }

    private void finish(Game g) {
        g.state = Game.State.PLAY;
        if (g.inv.casts() <= 0) g.hud.toast("Hết lượt câu hôm nay - sang ngày mới sẽ có lượt mới!");
        else if (g.inv.bait() <= 0) g.hud.toast("Hết mồi - mua thêm ở sạp mồi hoặc cửa hàng.");
    }

    public void renderWorld(Graphics2D g, Game game, double time) {
        if (game.state != Game.State.FISHING) return;
        double px = game.player.x, py = game.player.y;
        int hx = (int) px + 5, hy = (int) py - 9, tx = (int) px + 17, ty = (int) py + 4;
        g.setColor(new Color(0x7A4A22));
        g.drawLine(hx, hy, tx, ty);
        g.setColor(new Color(0xC89658));
        g.drawLine(hx, hy - 1, tx, ty - 1);

        double dip = phase == Phase.BITE ? 2 + Math.sin(time * 40) * 1.5 : Math.sin(time * 3) * 1.0;
        int bobY = (int) (by + dip);
        g.setColor(new Color(255, 255, 255, 200));
        int steps = 14;
        int lx = tx, ly = ty;
        for (int i = 1; i <= steps; i++) {
            double k = i / (double) steps;
            int x = (int) Math.round(tx + (bx - tx) * k);
            int y = (int) Math.round(ty + (bobY - ty) * k + Math.sin(k * Math.PI) * 6);
            g.drawLine(lx, ly, x, y);
            lx = x;
            ly = y;
        }
        int ring = (int) ((time * 6) % 8);
        g.setColor(new Color(255, 255, 255, 150 - ring * 15));
        g.drawOval((int) bx - 3 - ring, bobY + 1 - ring / 2, 6 + ring * 2, 2 + ring);
        g.setColor(new Color(0xD8342A));
        g.fillRect((int) bx - 2, bobY - 3, 4, 3);
        g.setColor(Color.WHITE);
        g.fillRect((int) bx - 2, bobY, 4, 2);
        if (phase == Phase.BITE) g.drawImage(Sprites.exclaimBubble(), (int) px - 9, (int) py - 46, null);
    }

    public void renderUi(Graphics2D g, Game game, double time) {
        int cx = Const.UI_W / 2;
        if (phase == Phase.WAIT) {
            String s = "Đang chờ cá cắn câu" + ".".repeat(1 + (int) (time * 2) % 3);
            int w = Math.max(Ui.width(g, s, 24), Ui.width(g, "[Esc] thu dây (hoàn lại lượt và mồi)", 18)) + 56;
            int x = cx - w / 2, y = Const.UI_H - 210;
            Ui.pill(g, x, y, w, 70, new Color(0xFFF3D6));
            Ui.centered(g, s, cx - 12, y + 30, 24, Ui.TEXT);
            Ui.ink(g, "[Esc] thu dây (hoàn lại lượt và mồi)", x + 28, y + 56, 18, Ui.BORDER);
        } else if (phase == Phase.BITE) {
            int w = 640, h = 110, x = cx - w / 2, y = Const.UI_H - 240;
            Ui.panel(g, x, y, w, h);
            Ui.inkCentered(g, "Cá cắn câu!  Nhấn [E] khi vạch vào vùng xanh", cx, y + 34, 24, Ui.RED);
            int bx0 = x + 40, bw = w - 80, by0 = y + 54, bh = 28;
            g.setColor(new Color(0x5E3A22));
            g.fillRoundRect(bx0 - 3, by0 - 3, bw + 6, bh + 6, 14, 14);
            g.setColor(new Color(0xFFF6DE));
            g.fillRoundRect(bx0, by0, bw, bh, 10, 10);
            int zw = (int) Math.round(bw * rod.zone), zx = bx0 + (bw - zw) / 2;
            g.setColor(new Color(0x7ED36A));
            g.fillRect(zx, by0, zw, bh);
            g.setColor(new Color(0x3F9A32));
            g.fillRect(zx, by0, 2, bh);
            g.fillRect(zx + zw - 2, by0, 2, bh);
            int mx = bx0 + (int) Math.round(bw * pos);
            g.setColor(new Color(0x4A2E1A));
            g.fillRect(mx - 3, by0 - 8, 6, bh + 16);
            g.setColor(Color.WHITE);
            g.fillRect(mx - 1, by0 - 6, 2, bh + 12);
            Ui.ink(g, "Trượt", bx0, by0 + bh + 18, 16, Ui.BORDER);
            Ui.ink(g, "Trượt", bx0 + bw - Ui.width(g, "Trượt", 16), by0 + bh + 18, 16, Ui.BORDER);
            Ui.inkCentered(g, "Cá quý", cx, by0 + bh + 18, 16, new Color(0x3F9A32));
        } else {
            int w = 460, h = 150, x = cx - w / 2, y = Const.UI_H / 2 - 170;
            Ui.panel(g, x, y, w, h);
            if (caught == null) {
                Ui.inkCentered(g, "Cá đã thoát mất!", cx, y + 62, 32, Ui.RED);
                Ui.inkCentered(g, "Dừng vạch gần vùng xanh để dễ trúng hơn nhé.", cx, y + 100, 22, Ui.TEXT);
            } else {
                Ui.icon(g, Sprites.productIcon(caught), x + 90, y + h / 2, 7);
                Ui.ink(g, "Câu được " + caught.label + "!", x + 150, y + 62, 30, Ui.TEXT);
                Ui.ink(g, (sweet ? "Trúng vùng xanh!  " : "") + "Bán được " + caught.price + " vàng", x + 150, y + 100, 22,
                        sweet ? new Color(0x3F9A32) : Ui.BORDER_D);
            }
            Ui.inkCentered(g, "Còn " + game.inv.casts() + "/" + farm.item.Inventory.MAX_CASTS + " lượt  ·  " + game.inv.bait() + " mồi",
                    cx, y + h - 14, 18, Ui.BORDER);
        }
    }
}
