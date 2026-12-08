package farm.entity;

import farm.audio.SoundService;
import farm.core.Const;
import farm.core.Direction;
import farm.core.Game;
import farm.core.Input;
import farm.gfx.Look;
import farm.gfx.Sprites;
import farm.item.Tool;
import farm.world.World;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

// Nhân vật người chơi.
public class Player extends Entity {
    private static final double HW = 4, HH = 4;
    private final BufferedImage[][] sprites = Sprites.humanoid(
            new Look(0x5A3018, 0xF0C090, 0xC8502A, 0x3A4A6A, 0x3A2A1E).accent(0xF2B824));

    public Direction facing = Direction.DOWN;
    public boolean moving;
    public double energy = 100;
    private double anim, actTimer, actTotal = 0.28;
    private Tool actTool = Tool.HAND;

    public Player(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public int maxEnergy(int level) { return 100 + (level - 1) * 10; }

    public boolean busy() { return actTimer > 0; }

    public void swing(Tool t) {
        actTool = t;
        actTimer = actTotal;
    }

    private static final class Stepper {
        double ax, ay;
        int key = 99;
    }

    private final Stepper keyStep = new Stepper();
    private final Stepper walkStep = new Stepper();

    private boolean stepPixels(World w, Stepper s, double dx, double dy) {
        int key = (int) Math.signum(dx) * 3 + (int) Math.signum(dy);
        if (key != s.key) {
            s.ax = 0;
            s.ay = 0;
            s.key = key;
        }
        s.ax += dx;
        s.ay += dy;
        int sx = (int) s.ax, sy = (int) s.ay;
        s.ax -= sx;
        s.ay -= sy;
        boolean moved = false;
        for (int i = Math.abs(sx); i > 0; i--) {
            if (move(w, Integer.signum(sx), 0, HW, HH)) moved = true;
            else { s.ax = 0; break; }
        }
        for (int i = Math.abs(sy); i > 0; i--) {
            if (move(w, 0, Integer.signum(sy), HW, HH)) moved = true;
            else { s.ay = 0; break; }
        }
        return moved;
    }

    public boolean walk(World w, double dx, double dy, double dt) {
        boolean moved = stepPixels(w, walkStep, dx, dy);
        moving = moved;
        if (moved) anim += dt * 8;
        SoundService.footStep(dt, moved, false);
        return moved;
    }

    public int tileX() { return (int) Math.floor(x / Const.TILE); }

    public int tileY() { return (int) Math.floor((y - 1) / Const.TILE); }

    public int targetX() { return tileX() + facing.dx; }

    public int targetY() { return tileY() + facing.dy; }

    public Rectangle2D interactRect() {
        double rx = x - 7 + facing.dx * 8, ry = y - 12 + facing.dy * 8;
        return new Rectangle2D.Double(rx, ry, 14, 16);
    }

    @Override
    public void update(Game game, double dt) {
        if (actTimer > 0) {
            actTimer -= dt;
            moving = false;
            keyStep.key = 99;
            return;
        }
        Input in = game.input;
        int dx = 0, dy = 0;
        if (in.anyDown(KeyEvent.VK_LEFT, KeyEvent.VK_A)) dx -= 1;
        if (in.anyDown(KeyEvent.VK_RIGHT, KeyEvent.VK_D)) dx += 1;
        if (in.anyDown(KeyEvent.VK_UP, KeyEvent.VK_W)) dy -= 1;
        if (in.anyDown(KeyEvent.VK_DOWN, KeyEvent.VK_S)) dy += 1;

        moving = dx != 0 || dy != 0;
        if (!moving) {
            keyStep.key = 99;
            return;
        }
        if (dx != 0 && dy == 0) facing = dx > 0 ? Direction.RIGHT : Direction.LEFT;
        else if (dy != 0 && dx == 0) facing = dy > 0 ? Direction.DOWN : Direction.UP;
        else if (facing == Direction.UP || facing == Direction.DOWN) facing = dx > 0 ? Direction.RIGHT : Direction.LEFT;

        boolean run = in.isDown(KeyEvent.VK_SHIFT);
        double speed = run ? 98 : 64;
        double len = Math.sqrt(dx * dx + dy * dy);
        boolean moved = stepPixels(game.world, keyStep, dx / len * speed * dt, dy / len * speed * dt);
        if (moved) anim += dt * (run ? 11 : 8);
        SoundService.footStep(dt, moved, run);
    }

    @Override
    public void render(Graphics2D g) {
        shadow(g, 12, 5);
        int frame = moving ? (int) anim % 4 : 0;
        BufferedImage im = sprites[facing.ordinal()][frame];
        double p = actTimer > 0 ? 1 - actTimer / actTotal : 0;
        int lunge = actTimer > 0 ? (int) Math.round(Math.sin(p * Math.PI) * 2) : 0;
        int px = (int) Math.round(x) - 8 + facing.dx * lunge;
        int py = (int) Math.round(y) - 22 + facing.dy * lunge;
        boolean toolBehind = facing == Direction.UP;
        if (actTimer > 0 && toolBehind) drawTool(g, p);
        g.drawImage(im, px, py, null);
        if (actTimer > 0 && !toolBehind) drawTool(g, p);
    }

    private void drawTool(Graphics2D g, double p) {
        BufferedImage icon = Sprites.toolIcon(actTool);
        double sign = facing == Direction.LEFT ? -1 : 1;
        double ang = sign * Math.toRadians(-70 + 140 * p);
        if (facing == Direction.UP || facing == Direction.DOWN) ang = Math.toRadians(-70 + 140 * p);
        double cx = x + facing.dx * 9, cy = y - 10 + facing.dy * 6;
        AffineTransform old = g.getTransform();
        g.translate(cx, cy);
        g.rotate(ang);
        g.drawImage(icon, -icon.getWidth() / 2, -icon.getHeight() / 2, null);
        g.setTransform(old);
    }
}
