package farm.entity;

import farm.core.Game;
import farm.gfx.Drawable;
import farm.world.World;

import java.awt.Color;
import java.awt.Graphics2D;

public abstract class Entity implements Drawable {
    public double x, y;

    public abstract void update(Game game, double dt);

    @Override
    public double sortY() { return y; }

    protected boolean move(World w, double dx, double dy, double hw, double h) {
        boolean moved = false;
        if (dx != 0 && !w.blocked(x + dx, y, hw, h)) {
            x += dx;
            moved = true;
        }
        if (dy != 0 && !w.blocked(x, y + dy, hw, h)) {
            y += dy;
            moved = true;
        }
        return moved;
    }

    protected void shadow(Graphics2D g, int w, int h) {
        g.setColor(new Color(0, 0, 0, 55));
        g.fillOval((int) Math.round(x) - w / 2, (int) Math.round(y) - h / 2 - 1, w, h);
    }
}
