package farm.world;

import farm.audio.Sfx;
import farm.core.Game;
import farm.core.Interactable;
import farm.gfx.Drawable;
import farm.gfx.TroughSprites;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
 
public final class Trough implements Interactable, Drawable {
    public static final int MAX = 25;
    public static final int PER_CLICK = 5;

    public final Zone zone;
    public final int px, py;
    public int amount;

    public Trough(Zone zone, int tileX, int tileY) {
        this.zone = zone;
        this.px = tileX * 16 - 1;
        this.py = (tileY + 1) * 16 - TroughSprites.H + 2;
    }

    public double eatX(int slot) { return px + TroughSprites.W / 2.0 + slot * 9; }
    public double eatY() { return py + TroughSprites.H + 3; }

    public boolean take() {
        if (amount <= 0) return false;
        amount--;
        return true;
    }

    @Override
    public Rectangle2D interactBounds() {
        return new Rectangle2D.Double(px - 8, py - 4, TroughSprites.W + 16, TroughSprites.H + 14);
    }

    @Override
    public String prompt(Game g) {
        if (!zone.unlocked) return null;
        return "Đổ thức ăn vào máng  (" + amount + "/" + MAX + ", túi: " + g.inv.feed() + ")";
    }

    @Override
    public void interact(Game g) {
        if (amount >= MAX) {
            g.hud.toast("Máng đã đầy (" + MAX + "/" + MAX + ").");
            return;
        }
        if (g.inv.feed() <= 0) {
            Sfx.error();
            g.hud.toast("Hết thức ăn! Mua thêm ở cửa hàng nhé.");
            return;
        }
        int n = Math.min(PER_CLICK, Math.min(g.inv.feed(), MAX - amount));
        for (int i = 0; i < n; i++) g.inv.useFeed();
        amount += n;
        Sfx.plant();
        g.particles.sparkle(px + TroughSprites.W / 2.0, py + 8, 0xF4D868, 8);
        g.particles.text(px + TroughSprites.W / 2.0, py - 2, "+" + n, 0xFFF6E0);
        g.hud.toast("Đã đổ " + n + " phần thức ăn vào máng (" + amount + "/" + MAX + ").");
    }

    @Override
    public double sortY() { return py + TroughSprites.H - 4; }

    @Override
    public void render(Graphics2D g) {
        BufferedImage im = TroughSprites.trough(TroughSprites.level(amount, MAX));
        g.drawImage(im, px, py, null);
    }
}
