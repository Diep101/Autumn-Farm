package farm.gfx;

import java.awt.Graphics2D;

public interface Drawable {
    double sortY();

    void render(Graphics2D g);
}
