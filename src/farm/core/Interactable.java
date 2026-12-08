package farm.core;

import java.awt.geom.Rectangle2D;

public interface Interactable {
    Rectangle2D interactBounds();

    String prompt(Game game);

    void interact(Game game);
}
