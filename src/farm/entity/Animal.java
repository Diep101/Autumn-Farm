package farm.entity;

import farm.core.Game;
import farm.core.Interactable;
import farm.audio.Sfx;
import farm.gfx.Sprites;
import farm.item.Product;
import farm.world.Trough;
import farm.world.Zone;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;

// vật nuôi
public class Animal extends Entity implements Interactable {
    public enum Kind {
        CHICKEN("Gà", Product.EGG, 120, 3, 12),
        SHEEP("Cừu", Product.WOOL, 300, 5, 10),
        COW("Bò", Product.MILK, 500, 6, 9);

        public final String label;
        public final Product product;
        public final int price, xp, speed;

        Kind(String label, Product product, int price, int xp, int speed) {
            this.label = label;
            this.product = product;
            this.price = price;
            this.xp = xp;
            this.speed = speed;
        }

        public Zone.Id pen() {
            return this == CHICKEN ? Zone.Id.COOP : this == SHEEP ? Zone.Id.SHEEP : Zone.Id.BARN;
        }

        BufferedImage[][] sheet() {
            return this == CHICKEN ? Sprites.chicken() : this == SHEEP ? Sprites.sheep() : Sprites.cow();
        }
    }

    public final Kind kind;
    public final Zone zone;
    public boolean fed, ready;
    public Trough trough;                       // máng ăn của chuồng (có thể null)
    private int slot = new Random().nextInt(3) - 1;
    private boolean goingToEat;
    private double eatT;
    private final BufferedImage[][] sheet;
    private final Rectangle2D bounds;
    private final Rectangle2D avoid;
    private final Random rnd = new Random();
    private boolean right = true, walking;
    private double timer, tx, ty, anim;

    public Animal(Kind kind, Zone zone, Rectangle2D avoid) {
        this.kind = kind;
        this.zone = zone;
        this.avoid = avoid;
        this.sheet = kind.sheet();
        Rectangle2D p = zone.pixels();
        this.bounds = new Rectangle2D.Double(p.getX() + 8, p.getY() + 14, p.getWidth() - 16, p.getHeight() - 16);
        do {
            x = bounds.getX() + rnd.nextDouble() * bounds.getWidth();
            y = bounds.getY() + rnd.nextDouble() * bounds.getHeight();
        } while (avoid != null && avoid.contains(x, y));
        timer = rnd.nextDouble() * 3;
        right = rnd.nextBoolean();
    }

    public void nextDay() {
        if (fed) ready = true;
        fed = false;
    }

    @Override
    public void update(Game game, double dt) {
        if (updateEating(game, dt)) return;
        timer -= dt;
        if (!walking) {
            if (timer <= 0) {
                for (int i = 0; i < 12; i++) {
                    tx = bounds.getX() + rnd.nextDouble() * bounds.getWidth();
                    ty = bounds.getY() + rnd.nextDouble() * bounds.getHeight();
                    if (avoid == null || !avoid.contains(tx, ty)) break;
                }
                walking = true;
                timer = 6;
            }
            return;
        }
        double dx = tx - x, dy = ty - y, d = Math.hypot(dx, dy);
        if (d < 1.5 || timer <= 0) {
            walking = false;
            timer = 1 + rnd.nextDouble() * 3;
            return;
        }
        double sp = kind.speed * dt;
        double nx = x + dx / d * sp, ny = y + dy / d * sp;
        if (avoid != null && avoid.contains(nx, ny)) {
            walking = false;
            timer = 0.5;
            return;
        }
        x = nx;
        y = ny;
        if (Math.abs(dx) > 0.5) right = dx > 0;
        anim += dt * (kind == Kind.CHICKEN ? 8 : 5);
    }

    // tự động ăn. 
    private boolean updateEating(Game game, double dt) {
        boolean can = !fed && !ready && trough != null && trough.zone.unlocked && trough.amount > 0;
        if (!can) { goingToEat = false; eatT = 0; return false; }
        double ex = trough.eatX(slot), ey = trough.eatY();
        double dx = ex - x, dy = ey - y, d = Math.hypot(dx, dy);
        if (d > 2) {
            goingToEat = true;
            double sp = kind.speed * 1.4 * dt;
            x += dx / d * Math.min(sp, d);
            y += dy / d * Math.min(sp, d);
            if (Math.abs(dx) > 0.5) right = dx > 0;
            walking = true;
            anim += dt * (kind == Kind.CHICKEN ? 8 : 5);
            return true;
        }
        walking = false;
        eatT += dt;
        anim += dt * 6;
        if (eatT >= 2.2) {
            eatT = 0;
            goingToEat = false;
            if (trough.take()) {
                fed = true;
                Sfx.plant();
                game.particles.text(x, y - 18, "♥", 0xFF6A8A);
            }
            timer = 1 + rnd.nextDouble() * 2;
        }
        return true;
    }

    @Override
    public Rectangle2D interactBounds() {
        return new Rectangle2D.Double(x - 13, y - 14, 26, 18);
    }

    @Override
    public String prompt(Game game) {
        if (ready) return "Thu " + kind.product.label.toLowerCase() + " từ " + kind.label.toLowerCase();
        if (!fed) return "Cho " + kind.label.toLowerCase() + " ăn (thức ăn: " + game.inv.feed() + ")";
        return "Vuốt ve " + kind.label.toLowerCase();
    }

    @Override
    public void interact(Game g) {
        if (ready) {
            ready = false;
            g.inv.add(kind.product, 1);
            Sfx.pick();
            g.particles.text(x, y - 18, "+1 " + kind.product.label, 0xFFF6E0);
            g.particles.sparkle(x, y - 8, 0xFFE070, 6);
            g.gainXp(kind.xp);
        } else if (!fed) {
            if (g.inv.useFeed()) {
                fed = true;
                Sfx.plant();
                g.particles.sparkle(x, y - 10, 0xFF6A8A, 5);
                g.particles.text(x, y - 18, "♥", 0xFF6A8A);
            } else {
                Sfx.error();
                g.hud.toast("Hết thức ăn! Mua thêm ở cửa hàng nhé.");
            }
        } else {
            g.particles.sparkle(x, y - 10, 0xFF6A8A, 4);
            g.particles.text(x, y - 18, "♥", 0xFF6A8A);
        }
    }

    @Override
    public void render(Graphics2D g) {
        int frame;
        if (kind == Kind.CHICKEN) frame = walking ? (int) anim % 2 : ((int) (anim * 0.6 + x) % 3 == 0 ? 2 : 0);
        else frame = walking ? new int[]{0, 1, 0, 2}[(int) anim % 4] : 0;
        if (eatT > 0 && !walking) frame = kind == Kind.CHICKEN ? ((int) (anim * 2) % 2 == 0 ? 2 : 0) : 0;
        BufferedImage im = sheet[right ? 0 : 1][frame];
        int bob = eatT > 0 && !walking && kind != Kind.CHICKEN ? (int) Math.round(Math.abs(Math.sin(anim * 1.5)) * 2) : 0;
        g.drawImage(im, (int) Math.round(x) - im.getWidth() / 2, (int) Math.round(y) - im.getHeight() + 2 + bob, null);
    }

    // biểu tượng trạng thái
    public void renderStatus(Graphics2D g, double time) {
        if (!ready && fed) return;
        BufferedImage im = sheet[0][0];
        int top = (int) Math.round(y) - im.getHeight() + 2;
        int bob = (int) Math.round(Math.sin(time * 4 + x) * 1.2);
        int cx = (int) Math.round(x), cy = top - 8 + bob;
        g.setColor(new Color(255, 255, 255, 220));
        g.fillOval(cx - 7, cy - 7, 14, 14);
        g.setColor(new Color(0x8A5A3A));
        g.drawOval(cx - 7, cy - 7, 13, 13);
        BufferedImage ic = ready ? Sprites.productIcon(kind.product) : Sprites.feedIcon();
        g.drawImage(ic, cx - 6, cy - 6, null);
    }
}
