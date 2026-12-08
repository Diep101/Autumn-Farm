package farm.world;

import farm.gfx.Drawable;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.function.BooleanSupplier;

// vật thể tĩnh
public class Prop implements Drawable {
    public final BufferedImage img;
    public final int x, y;               // góc trên-trái
    public final double sortY;
    public BooleanSupplier visible = () -> true;

    public Prop(BufferedImage img, int x, int y, double sortY) {
        this.img = img;
        this.x = x;
        this.y = y;
        this.sortY = sortY;
    }

    public static Prop onTile(BufferedImage img, int tx, int ty) {
        int px = tx * 16 + 8 - img.getWidth() / 2;
        int py = (ty + 1) * 16 - img.getHeight();
        return new Prop(img, px, py, (ty + 1) * 16 - 1);
    }

    public Prop showIf(BooleanSupplier s) {
        visible = s;
        return this;
    }

    @Override public double sortY() { return sortY; }

    @Override public void render(Graphics2D g) {
        if (visible.getAsBoolean()) g.drawImage(img, x, y, null);
    }

    public boolean overlaps(int vx, int vy, int vw, int vh) {
        return x + img.getWidth() >= vx && x <= vx + vw && y + img.getHeight() >= vy && y <= vy + vh;
    }
}
