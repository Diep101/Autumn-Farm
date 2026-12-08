package farm.world;

import farm.core.Game;
import farm.core.Interactable;
import farm.item.Inventory;

import java.awt.geom.Rectangle2D;

public final class FishingSpot {
    private FishingSpot() {}

    public static final class Pier implements Interactable {
        @Override
        public Rectangle2D interactBounds() { return new Rectangle2D.Double(38 * 16, 16 * 16, 4 * 16, 3.6 * 16); }

        @Override
        public String prompt(Game g) {
            if (g.inv.rod() == 0) return "Câu cá (cần mua cần câu)";
            return "Câu cá  (" + g.inv.casts() + "/" + Inventory.MAX_CASTS + " lượt, " + g.inv.bait() + " mồi)";
        }

        @Override
        public void interact(Game g) {
            if (g.inv.rod() == 0) {
                g.say("Bến câu", "Bạn chưa có cần câu.", "Hãy mua ở sạp bên cạnh bến hoặc ở cửa hàng (mục \"Câu cá\").");
            } else if (g.inv.casts() <= 0) {
                g.say("Bến câu", "Hôm nay bạn đã dùng hết " + Inventory.MAX_CASTS + " lượt câu.",
                        "Đi ngủ để sang ngày mới, bạn sẽ có lượt câu mới!");
            } else if (g.inv.bait() <= 0) {
                g.say("Bến câu", "Hết mồi câu rồi!", "Mua thêm ở sạp bên cạnh bến hoặc ở cửa hàng (mục \"Câu cá\").");
            } else {
                g.fishing.start(g);
            }
        }
    }

    public static final class Stall implements Interactable {
        @Override
        public Rectangle2D interactBounds() { return new Rectangle2D.Double(35 * 16, 13 * 16, 4 * 16, 3 * 16); }

        @Override
        public String prompt(Game g) { return "Mua cần câu & mồi"; }

        @Override
        public void interact(Game g) { g.openShop(4); }
    }
}
