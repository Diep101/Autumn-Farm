package farm.core;

import farm.audio.Sfx;
import farm.entity.Player;
import farm.item.CropType;
import farm.item.Product;
import farm.item.Tool;
import farm.world.Plot;
import farm.world.Zone;

public final class Actions {
    private Actions() {
    }

    private static boolean spend(Game g, double cost) {
        if (g.player.energy < cost) {
            Sfx.error();
            g.hud.toast("Hết sức rồi! Nhấn F để ăn hoặc về nhà ngủ.");
            return false;
        }
        g.player.energy -= cost;
        return true;
    }

    private static void fail(Game g, String msg) {
        Sfx.error();
        g.hud.toast(msg);
    }

    // Space để dùng công cụ
    public static void useTool(Game g) {
        Player p = g.player;
        useTool(g, p.targetX(), p.targetY());
    }

    // Dùng công cụ bằng chuột
    public static void useTool(Game g, int tx, int ty) {
        Player p = g.player;
        if (p.busy())
            return;
        Plot plot = g.world.plotAt(tx, ty);
        double cx = tx * 16 + 8, cy = ty * 16 + 8;
        if (plot == null) {
            Zone z = g.world.zoneAt(tx, ty);
            if (z != null && !z.unlocked)
                fail(g, "Khu này chưa mở khoá - hãy ghé cửa hàng!");
            else if (g.tool != Tool.HAND)
                fail(g, "Chỉ dùng được trong khu ruộng / vườn cây.");
            return;
        }
        switch (g.tool) {
            case HOE:
                if (plot.treeSlot)
                    fail(g, "Chỗ này dành để trồng cây ăn quả.");
                else if (plot.crop != null)
                    fail(g, "Ô này đang có cây.");
                else if (plot.tilled)
                    fail(g, "Đất đã được xới rồi.");
                else if (spend(g, 2)) {
                    plot.tilled = true;
                    plot.watered = g.weather == Weather.RAINY;
                    p.swing(g.tool);
                    g.particles.burst(cx, cy + 2, 0x8A5A32, 9);
                    Sfx.till();
                }
                break;
            case WATER:
                if (!plot.tilled)
                    fail(g, "Cần xới đất trước.");
                else if (plot.watered)
                    fail(g, plot.crop == null ? "Đất đã được tưới rồi." : "Cây đã được tưới rồi.");
                else if (spend(g, 1)) {
                    plot.watered = true;
                    p.swing(g.tool);
                    g.particles.sparkle(cx, cy, 0x6EB4F0, 9);
                    Sfx.water();
                }
                break;
            case SEED:
                plantSeed(g, plot, cx, cy);
                break;
            default:
                harvest(g, plot, cx, cy);
        }
    }

    private static void plantSeed(Game g, Plot plot, double cx, double cy) {
        CropType s = g.seed;
        if (plot.crop != null)
            fail(g, "Ô này đã có cây.");
        else if (s.tree != plot.treeSlot)
            fail(g, s.tree ? "Cây ăn quả chỉ trồng được trong vườn cây." : "Hạt giống này trồng ngoài ruộng.");
        else if (!plot.tilled)
            fail(g, "Cần xới đất trước.");
        else if (g.level.level() < s.reqLevel)
            fail(g, "Cần đạt cấp " + s.reqLevel + " để trồng " + s.label.toLowerCase() + ".");
        else if (g.inv.seeds(s) <= 0)
            fail(g, "Hết " + s.seedName().toLowerCase() + " - mua thêm ở cửa hàng.");
        else if (spend(g, 1)) {
            g.inv.useSeed(s);
            plot.plant(s);
            g.player.swing(Tool.SEED);
            g.particles.sparkle(cx, cy, 0x9AE07A, 7);
            Sfx.plant();
        }
    }

    private static void harvest(Game g, Plot plot, double cx, double cy) {
        if (plot.crop == null)
            return;
        if (!plot.mature()) {
            String extra = plot.watered ? "" : " (hôm nay chưa tưới)";
            fail(g, "Chưa chín - còn " + plot.daysLeft() + " ngày tưới" + extra + ".");
            return;
        }
        if (!spend(g, 1))
            return;
        CropType c = plot.crop;
        int n = plot.yield();
        plot.harvest(g.weather == Weather.RAINY);
        g.inv.add(c.product, n);
        g.player.swing(Tool.HAND);
        g.particles.burst(cx, cy - 2, c.color, 10);
        g.particles.text(cx, cy - 10, "+" + n + " " + c.label, 0xFFF6E0);
        Sfx.harvest();
        g.gainXp(c.xp);
    }

    public static void eat(Game g) {
        Product[] order = { Product.CARROT, Product.APPLE, Product.ORANGE, Product.TOMATO, Product.PUMPKIN };
        int[] gain = { 20, 25, 30, 30, 60 };
        int max = g.player.maxEnergy(g.level.level());
        if (g.player.energy >= max - 1) {
            g.hud.toast("Bạn đang no căng rồi.");
            return;
        }
        for (int i = 0; i < order.length; i++) {
            if (g.inv.count(order[i]) > 0) {
                g.inv.remove(order[i], 1);
                g.player.energy = Math.min(max, g.player.energy + gain[i]);
                g.particles.text(g.player.x, g.player.y - 30, "+" + gain[i] + " thể lực", 0xFF8A8A);
                Sfx.plant();
                return;
            }
        }
        fail(g, "Không có gì để ăn (cà rốt, táo, cam, cà chua, bí ngô).");
    }
}
