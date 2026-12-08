package farm.world;

import farm.core.Game;
import farm.core.Interactable;

import java.awt.geom.Rectangle2D;

public class LockSign implements Interactable {
    private final Zone zone;

    public LockSign(Zone zone) { this.zone = zone; }

    @Override
    public Rectangle2D interactBounds() {
        return new Rectangle2D.Double((zone.gateX() - 0.5) * 16, (zone.gateY() - 0.6) * 16, 3 * 16, 3.2 * 16);
    }

    @Override
    public String prompt(Game game) { return zone.unlocked ? null : "Xem " + zone.name; }

    @Override
    public void interact(Game game) {
        game.say("Biển gỗ", zone.name + " đang bị khoá.",
                zone.desc,
                "Giá mở khoá: " + zone.price + " vàng  •  Yêu cầu cấp " + zone.reqLevel + ".",
                "Hãy đến cửa hàng (mục \"Mở khoá\") để mua nhé!");
    }
}
