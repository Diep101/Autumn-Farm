package farm.world;

import farm.core.Game;
import farm.core.Interactable;
import farm.item.DeliveryBoard;

import java.awt.geom.Rectangle2D;

public final class DeliverySpot implements Interactable {
    @Override
    public Rectangle2D interactBounds() { return new Rectangle2D.Double(32 * 16, 8 * 16, 5 * 16, 2.6 * 16); }

    @Override
    public String prompt(Game g) {
        if (!g.board.unlocked(g)) return "Bảng giao hàng  (mở khoá ở cấp " + DeliveryBoard.UNLOCK_LEVEL + ")";
        int n = g.board.accepted().size();
        return n > 0 ? "Bảng giao hàng  (" + n + " đơn đang nhận)" : "Bảng giao hàng";
    }

    @Override
    public void interact(Game g) {
        if (g.board.unlocked(g)) g.openBoard();
        else g.hud.toast("Bảng giao hàng mở khoá ở cấp " + DeliveryBoard.UNLOCK_LEVEL + "!");
    }
}
