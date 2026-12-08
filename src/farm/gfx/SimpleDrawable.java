package farm.gfx;

import java.awt.Graphics2D;
import java.util.function.Consumer;

public final class SimpleDrawable implements Drawable {
    private final double sortY;
    private final Consumer<Graphics2D> painter;

    public SimpleDrawable(double sortY, Consumer<Graphics2D> painter) {
        this.sortY = sortY;
        this.painter = painter;
    }

    @Override
    public double sortY() { return sortY; }

    @Override
    public void render(Graphics2D g) { painter.accept(g); }
}
