package farm.entity;

import farm.core.Direction;
import farm.core.Game;
import farm.core.Interactable;
import farm.gfx.Look;
import farm.gfx.Sprites;
import farm.item.CropType;
import farm.item.Product;
import farm.item.Quest;
import farm.world.Zone;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// dân làng
public class Npc extends Entity implements Interactable {
    public final String name;
    protected final BufferedImage[][] sprites;
    protected Direction dir = Direction.DOWN;
    protected boolean stationary;
    private final double hx, hy, radius;
    private final String[] idleLines;
    private final Random rnd = new Random();
    private double timer = 1, tx, ty, anim;
    private boolean walking;

    public Quest quest;
    public boolean accepted;

    public Npc(String name, Look look, double x, double y, double radius, String... idleLines) {
        this.name = name;
        this.sprites = Sprites.humanoid(look);
        this.x = x;
        this.y = y;
        this.hx = x;
        this.hy = y;
        this.radius = radius;
        this.idleLines = idleLines;
        this.stationary = radius <= 0;
    }

    @Override
    public void update(Game game, double dt) {
        if (stationary) return;
        timer -= dt;
        if (!walking) {
            if (timer <= 0) {
                tx = hx + (rnd.nextDouble() * 2 - 1) * radius * 16;
                ty = hy + (rnd.nextDouble() * 2 - 1) * radius * 16 * 0.6;
                walking = true;
                timer = 4;
            }
            return;
        }
        double dx = tx - x, dy = ty - y, d = Math.hypot(dx, dy);
        if (d < 2 || timer <= 0) {
            walking = false;
            timer = 1.5 + rnd.nextDouble() * 3.5;
            return;
        }
        double sp = 22 * dt;
        boolean moved = move(game.world, dx / d * sp, 0, 4, 4);
        moved |= move(game.world, 0, dy / d * sp, 4, 4);
        if (!moved) {
            walking = false;
            timer = 1;
            return;
        }
        anim += dt * 6;
        dir = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? Direction.RIGHT : Direction.LEFT) : (dy > 0 ? Direction.DOWN : Direction.UP);
    }

    public void faceTowards(double px, double py) {
        double dx = px - x, dy = py - y;
        dir = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? Direction.RIGHT : Direction.LEFT) : (dy > 0 ? Direction.DOWN : Direction.UP);
        walking = false;
        timer = 2.5;
    }

    public void rollQuest(Game g) {
        if (stationary) return;
        List<Product> pool = new ArrayList<>();
        for (CropType c : CropType.values()) {
            if (c.reqLevel > g.level.level() + 1) continue;
            if (c.tree && !g.world.zone(Zone.Id.ORCHARD).unlocked) continue;
            pool.add(c.product);
        }
        if (g.world.zone(Zone.Id.COOP).unlocked) pool.add(Product.EGG);
        if (g.world.zone(Zone.Id.BARN).unlocked) pool.add(Product.MILK);
        if (g.world.zone(Zone.Id.SHEEP).unlocked) pool.add(Product.WOOL);
        Product p = pool.get(rnd.nextInt(pool.size()));
        int amount = Math.max(2, Math.min(8, (120 + rnd.nextInt(180)) / p.price));
        int gold = (int) Math.round(p.price * amount * 1.6 / 5.0) * 5;
        quest = new Quest(p, amount, gold, 8 + amount * 3);
        accepted = false;
    }

    public boolean isShopkeeper() { return stationary; }

    public boolean wantsBubble(Game g) {
        return quest != null && (!accepted || g.inv.count(quest.product) >= quest.amount);
    }

    protected void talk(Game g) {
        if (quest == null) {
            g.say(name, idleLines[rnd.nextInt(idleLines.length)]);
            return;
        }
        if (!accepted) {
            accepted = true;
            g.say(name, "Chào bạn! Nhà tôi đang cần " + quest.amount + " " + quest.product.label.toLowerCase() + ".",
                    "Giao giúp tôi nhé, tôi trả " + quest.gold + " vàng và bạn nhận thêm " + quest.xp + " XP!");
            g.hud.toast("Nhiệm vụ mới: " + quest.text());
            return;
        }
        int have = g.inv.count(quest.product);
        if (have >= quest.amount) {
            g.inv.remove(quest.product, quest.amount);
            g.inv.addGold(quest.gold);
            farm.audio.Sfx.coin();
            g.say(name, "Tuyệt vời! Đúng thứ tôi cần đây.", "Nhận " + quest.gold + " vàng và " + quest.xp + " XP nhé!");
            g.particles.text(x, y - 34, "+" + quest.gold + "g", 0xF2B824);
            g.gainXp(quest.xp);
            quest = null;
        } else {
            g.say(name, "Tôi cần " + quest.text().toLowerCase() + ".", "Bạn mới có " + have + "/" + quest.amount + ". Cố lên nhé!");
        }
    }

    @Override
    public Rectangle2D interactBounds() {
        return new Rectangle2D.Double(x - 11, y - 18, 22, 22);
    }

    @Override
    public String prompt(Game game) { return "Nói chuyện với " + name; }

    @Override
    public void interact(Game game) {
        faceTowards(game.player.x, game.player.y);
        talk(game);
    }

    @Override
    public void render(Graphics2D g) {
        shadow(g, 12, 5);
        int frame = walking ? (int) anim % 4 : 0;
        g.drawImage(sprites[dir.ordinal()][frame], (int) Math.round(x) - 8, (int) Math.round(y) - 22, null);
    }
    
    public void renderBubble(Graphics2D g, Game game, double time) {
        if (!wantsBubble(game)) return;
        BufferedImage b = Sprites.exclaimBubble();
        int bob = (int) Math.round(Math.sin(time * 4 + x) * 1.5);
        g.drawImage(b, (int) Math.round(x) - b.getWidth() / 2, (int) Math.round(y) - 22 - b.getHeight() - 1 + bob, null);
    }
}
