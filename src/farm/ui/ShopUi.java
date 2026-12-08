package farm.ui;

import farm.core.Const;
import farm.core.Game;
import farm.audio.Sfx;
import farm.entity.Animal;
import farm.gfx.FishingSprites;
import farm.gfx.Sprites;
import farm.item.CropType;
import farm.item.Inventory;
import farm.item.Product;
import farm.item.Rod;
import farm.world.Zone;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

// Cửa hàng
public class ShopUi {
    private interface Action { void run(Game g, boolean bulk); }

    private static final class Row {
        BufferedImage icon;
        String title = "", right = "", desc = "";
        boolean enabled = true;
        Action act;
    }

    private static final String[] TABS = {"Hạt giống", "Bán", "Mở khoá", "Vật nuôi", "Câu cá"};
    private final int[] sel = new int[TABS.length];
    private int tab;
    private int scroll;

    public void open() { open(0); }

    public void open(int t) {
        tab = Math.max(0, Math.min(TABS.length - 1, t));
        scroll = 0;
    }

    public void update(Game g) {
        List<Row> rows = rows(g);
        if (g.input.cancel()) {
            g.closeShop();
            return;
        }
        if (g.input.right()) { tab = (tab + 1) % TABS.length; scroll = 0; }
        if (g.input.left()) { tab = (tab + TABS.length - 1) % TABS.length; scroll = 0; }
        rows = rows(g);
        if (g.input.up()) sel[tab] = Math.max(0, sel[tab] - 1);
        if (g.input.downKey()) sel[tab] = Math.min(rows.size() - 1, sel[tab] + 1);
        sel[tab] = Math.max(0, Math.min(rows.size() - 1, sel[tab]));
        if (sel[tab] < scroll) scroll = sel[tab];
        if (sel[tab] >= scroll + 6) scroll = sel[tab] - 5;
        if (g.input.confirm()) {
            Row r = rows.get(sel[tab]);
            if (r.act == null || !r.enabled) Sfx.error();
            else r.act.run(g, g.input.isDown(KeyEvent.VK_SHIFT));
        }
    }

    private List<Row> rows(Game g) {
        switch (tab) {
            case 0: return seedRows(g);
            case 1: return sellRows(g);
            case 2: return zoneRows(g);
            case 3: return animalRows(g);
            default: return fishRows(g);
        }
    }

    private List<Row> seedRows(Game g) {
        List<Row> out = new ArrayList<>();
        for (CropType c : CropType.values()) {
            Row r = new Row();
            r.icon = Sprites.seedIcon(c);
            r.title = c.seedName() + "   (đang có " + g.inv.seeds(c) + ")";
            r.right = c.seedPrice + " vàng";
            r.desc = c.tree
                    ? "Cây ăn quả trồng trong vườn cây. Lớn sau " + c.growDays + " ngày, rồi cho 2 quả mỗi " + c.regrowDays + " ngày. Quả bán " + c.product.price + " vàng."
                    : "Chín sau " + c.growDays + " ngày tưới. Thu hoạch +" + c.xp + " XP, bán " + c.product.price + " vàng.";
            if (g.level.level() < c.reqLevel) {
                r.enabled = false;
                r.right = "Cấp " + c.reqLevel;
                r.desc = "Cần đạt cấp " + c.reqLevel + " để mua. " + r.desc;
            }
            r.act = (gm, bulk) -> {
                int n = bulk ? 5 : 1;
                n = Math.min(n, gm.inv.gold() / c.seedPrice);
                if (n <= 0) {
                    Sfx.error();
                    gm.hud.toast("Không đủ vàng!");
                    return;
                }
                gm.inv.spendGold(n * c.seedPrice);
                gm.inv.addSeeds(c, n);
                Sfx.coin();
            };
            out.add(r);
        }
        return out;
    }

    private List<Row> sellRows(Game g) {
        List<Row> out = new ArrayList<>();
        int total = 0;
        for (Product p : Product.values()) total += g.inv.count(p) * p.price;
        if (total > 0) {
            Row all = new Row();
            all.icon = Sprites.coinIcon();
            all.title = "Bán tất cả";
            all.right = "+" + total + " vàng";
            all.desc = "Bán toàn bộ nông sản và sản phẩm vật nuôi đang có.";
            all.act = (gm, bulk) -> {
                int sum = 0;
                for (Product p : Product.values()) {
                    int n = gm.inv.count(p);
                    if (n > 0) {
                        gm.inv.remove(p, n);
                        sum += n * p.price;
                    }
                }
                gm.inv.addGold(sum);
                Sfx.coin();
                gm.hud.toast("Đã bán được " + sum + " vàng!");
            };
            out.add(all);
        }
        for (Product p : Product.values()) {
            int n = g.inv.count(p);
            if (n <= 0) continue;
            Row r = new Row();
            r.icon = Sprites.productIcon(p);
            r.title = p.label + "   x" + n;
            r.right = p.price + " vàng / cái";
            r.desc = "E: bán 1 cái.   Shift+E: bán cả " + n + " cái (" + n * p.price + " vàng).";
            r.act = (gm, bulk) -> {
                int k = bulk ? gm.inv.count(p) : 1;
                if (k <= 0) return;
                gm.inv.remove(p, k);
                gm.inv.addGold(k * p.price);
                Sfx.coin();
            };
            out.add(r);
        }
        if (out.isEmpty()) {
            Row r = new Row();
            r.title = "Túi đồ trống";
            r.desc = "Hãy thu hoạch nông sản hoặc lấy trứng, sữa, len rồi quay lại nhé!";
            r.enabled = false;
            out.add(r);
        }
        return out;
    }

    private List<Row> zoneRows(Game g) {
        List<Row> out = new ArrayList<>();
        for (Zone z : g.world.zones) {
            if (z.unlocked) continue;
            Row r = new Row();
            r.icon = Sprites.coinIcon();
            r.title = z.name;
            r.right = z.price + " vàng";
            r.desc = z.desc + "  Yêu cầu cấp " + z.reqLevel + ".";
            if (g.level.level() < z.reqLevel) {
                r.enabled = false;
                r.right = "Cấp " + z.reqLevel;
            }
            r.act = (gm, bulk) -> {
                if (gm.inv.gold() < z.price) {
                    Sfx.error();
                    gm.hud.toast("Không đủ vàng!");
                    return;
                }
                gm.inv.spendGold(z.price);
                gm.world.unlock(z);
                Sfx.levelUp();
                gm.hud.toast("Đã mở khoá: " + z.name + "!");
                gm.particles.sparkle((z.gateX() + 1) * 16, z.gateY() * 16 + 8, 0xFFE070, 20);
                sel[2] = 0;
            };
            out.add(r);
        }
        if (out.isEmpty()) {
            Row r = new Row();
            r.title = "Bạn đã mở khoá mọi khu vực!";
            r.desc = "Nông trại của bạn đã đầy đủ. Hãy tiếp tục lên cấp và làm giàu nhé!";
            r.enabled = false;
            out.add(r);
        }
        return out;
    }

    private List<Row> fishRows(Game g) {
        List<Row> out = new ArrayList<>();
        Inventory inv = g.inv;
        Rod cur = Rod.of(inv.rod()), next = Rod.next(inv.rod());

        Row rod = new Row();
        rod.icon = FishingSprites.rodIcon();
        if (next == null) {
            rod.title = cur.label + "   (cấp tối đa)";
            rod.desc = cur.describe();
            rod.enabled = false;
        } else {
            rod.title = (cur == null ? "Mua " : "Nâng cấp lên ") + next.label.toLowerCase();
            rod.right = next.price + " vàng";
            rod.desc = (cur == null ? "Mở khoá câu cá ở bến gỗ. " : "Cần hiện tại: " + cur.label + ". ")
                    + next.describe() + "  Yêu cầu cấp " + next.reqLevel + ".";
            if (g.level.level() < next.reqLevel) {
                rod.enabled = false;
                rod.right = "Cấp " + next.reqLevel;
            }
            rod.act = (gm, bulk) -> {
                if (!gm.inv.spendGold(next.price)) {
                    Sfx.error();
                    gm.hud.toast("Không đủ vàng!");
                    return;
                }
                gm.inv.setRod(next.level());
                Sfx.levelUp();
                gm.hud.toast((cur == null ? "Đã mua " : "Đã nâng cấp: ") + next.label + "!");
            };
        }
        out.add(rod);

        Row bait = new Row();
        bait.icon = FishingSprites.baitIcon();
        bait.title = "Mồi câu x5   (đang có " + inv.bait() + ")";
        bait.right = "40 vàng";
        bait.desc = "E: mua 5 mồi.   Shift+E: mua 25 mồi (200 vàng). Mỗi lượt câu dùng 1 mồi.";
        bait.act = (gm, bulk) -> {
            int n = bulk ? 25 : 5, cost = n * 8;
            if (!gm.inv.spendGold(cost)) {
                Sfx.error();
                gm.hud.toast("Không đủ vàng!");
                return;
            }
            gm.inv.addBait(n);
            Sfx.coin();
        };
        out.add(bait);

        Row info = new Row();
        info.icon = Sprites.coinIcon();
        info.title = "Lượt câu hôm nay: " + inv.casts() + "/" + Inventory.MAX_CASTS;
        info.desc = "Mỗi ngày được " + Inventory.MAX_CASTS + " lượt câu, sang ngày mới được làm mới. Cá câu được bán ở mục \"Bán\".";
        out.add(info);
        return out;
    }

    private List<Row> animalRows(Game g) {
        List<Row> out = new ArrayList<>();
        for (Animal.Kind k : Animal.Kind.values()) {
            Zone z = g.world.zone(k.pen());
            int n = g.world.animalCount(k), cap = z.animalCap();
            Row r = new Row();
            r.icon = Sprites.productIcon(k.product);
            r.title = k.label + "   (" + n + "/" + cap + ")";
            r.right = k.price + " vàng";
            r.desc = "Cho ăn mỗi ngày để có " + k.product.label.toLowerCase() + " (bán " + k.product.price + " vàng). Nuôi trong " + z.name.toLowerCase() + ".";
            if (!z.unlocked) {
                r.enabled = false;
                r.right = "Đang khoá";
                r.desc = "Cần mở khoá " + z.name.toLowerCase() + " trước.";
            } else if (n >= cap) {
                r.enabled = false;
                r.desc = "Chuồng đã đầy.";
            }
            r.act = (gm, bulk) -> {
                if (!gm.inv.spendGold(k.price)) {
                    Sfx.error();
                    gm.hud.toast("Không đủ vàng!");
                    return;
                }
                gm.world.addAnimal(k, true);
                Sfx.coin();
                gm.hud.toast("Bạn có thêm 1 " + k.label.toLowerCase() + "!");
            };
            out.add(r);
        }
        Row f = new Row();
        f.icon = Sprites.feedIcon();
        f.title = "Thức ăn gia súc x5   (đang có " + g.inv.feed() + ")";
        f.right = "10 vàng";
        f.desc = "E: mua 5 phần.   Shift+E: mua 25 phần (50 vàng). Mỗi con ăn 1 phần mỗi ngày.";
        f.act = (gm, bulk) -> {
            int n = bulk ? 25 : 5, cost = n * 2;
            if (!gm.inv.spendGold(cost)) {
                Sfx.error();
                gm.hud.toast("Không đủ vàng!");
                return;
            }
            gm.inv.addFeed(n);
            Sfx.coin();
        };
        out.add(f);
        return out;
    }

    public void render(Graphics2D g, Game game) {
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRect(0, 0, Const.UI_W, Const.UI_H);
        int w = 980, h = 570, x = (Const.UI_W - w) / 2, y = (Const.UI_H - h) / 2;
        Ui.panel(g, x, y, w, h);

        int tx = x + 30;
        for (int i = 0; i < TABS.length; i++) {
            int tw = 140;
            boolean on = i == tab;
            Ui.pill(g, tx, y + 24, tw, 42, on ? Ui.GREEN : new Color(0xD8C08C));
            Ui.centered(g, TABS[i], tx + tw / 2, y + 53, 22, on ? Color.WHITE : Ui.TEXT);
            tx += tw + 10;
        }
        Ui.icon(g, Sprites.coinIcon(), x + w - 190, y + 46, 3);
        Ui.ink(g, String.valueOf(game.inv.gold()), x + w - 165, y + 56, 28, Ui.BORDER_D);

        List<Row> rows = rows(game);
        int rowH = 58, ly = y + 92;
        for (int i = 0; i < 6; i++) {
            int idx = scroll + i;
            if (idx >= rows.size()) break;
            Row r = rows.get(idx);
            int ry = ly + i * rowH;
            boolean on = idx == sel[tab];
            g.setColor(on ? new Color(0xFFF3D0) : new Color(0xE9D7AE));
            g.fillRoundRect(x + 24, ry, w - 48, rowH - 6, 16, 16);
            if (on) {
                g.setColor(Ui.GOLD);
                g.setStroke(new BasicStroke(3));
                g.drawRoundRect(x + 24, ry, w - 48, rowH - 6, 16, 16);
                g.setStroke(new BasicStroke(1));
            }
            Ui.icon(g, r.icon, x + 64, ry + (rowH - 6) / 2, 3);
            Color c = r.enabled ? Ui.TEXT : new Color(0x9A8A70);
            Ui.ink(g, r.title, x + 108, ry + 35, 24, c);
            if (!r.right.isEmpty())
                Ui.ink(g, r.right, x + w - 48 - Ui.width(g, r.right, 24) - 10, ry + 35, 24, r.enabled ? Ui.BORDER_D : new Color(0xB04A3A));
        }
        if (rows.size() > 6) {
            Ui.ink(g, scroll > 0 ? "▲" : " ", x + w - 44, ly + 14, 18, Ui.BORDER);
            Ui.ink(g, scroll + 6 < rows.size() ? "▼" : " ", x + w - 44, ly + 6 * rowH - 10, 18, Ui.BORDER);
        }

        Row cur = rows.get(sel[tab]);
        g.setColor(new Color(0x5A3A2A));
        g.fillRoundRect(x + 24, y + h - 112, w - 48, 58, 14, 14);
        drawWrapped(g, cur.desc, x + 44, y + h - 84, w - 90, 20, Ui.TEXT_L);
        Ui.ink(g, "[W/S] Chọn   [A/D] Đổi mục   [E] Mua/Bán   [Shift+E] Số lượng lớn   [Esc] Thoát", x + 30, y + h - 22, 18, Ui.BORDER);
    }

    private void drawWrapped(Graphics2D g, String s, int x, int y, int maxW, int size, Color c) {
        StringBuilder line = new StringBuilder();
        int ly = y;
        for (String word : s.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (Ui.width(g, test, size) > maxW && line.length() > 0) {
                Ui.ink(g, line.toString(), x, ly, size, c);
                ly += size + 8;
                line = new StringBuilder(word);
            } else line = new StringBuilder(test);
        }
        if (line.length() > 0) Ui.ink(g, line.toString(), x, ly, size, c);
    }


    // Tuong tac bang chuot
    private static final int PANEL_W = 980, PANEL_H = 570, VISIBLE_ROWS = 6;
    private static final int TAB_X = (Const.UI_W - PANEL_W) / 2 + 30;  
    private static final int TAB_Y = (Const.UI_H - PANEL_H) / 2 + 24;   
    private static final int TAB_W = 140, TAB_H = 42, TAB_STEP = 150;
    private static final int ROW_X = (Const.UI_W - PANEL_W) / 2 + 24;  
    private static final int ROW_W = PANEL_W - 48;                     
    private static final int ROW_TOP = (Const.UI_H - PANEL_H) / 2 + 92;
    private static final int ROW_H = 58, ROW_BOX_H = 52;
    
    private int tabAt(int x, int y) {
        if (y < TAB_Y || y > TAB_Y + TAB_H) return -1;
        for (int i = 0; i < TABS.length; i++) {
            int tx = TAB_X + i * TAB_STEP;
            if (x >= tx && x <= tx + TAB_W) return i;
        }
        return -1;
    }

    private int rowAt(int x, int y) {
        if (x < ROW_X || x > ROW_X + ROW_W) return -1;
        for (int i = 0; i < VISIBLE_ROWS; i++) {
            int ry = ROW_TOP + i * ROW_H;
            if (y >= ry && y <= ry + ROW_BOX_H) return i;
        }
        return -1;
    }

    private boolean insidePanel(int x, int y) {
        int px = (Const.UI_W - PANEL_W) / 2, py = (Const.UI_H - PANEL_H) / 2;
        return x >= px && x <= px + PANEL_W && y >= py && y <= py + PANEL_H;
    }

    public boolean hover(Game g, int x, int y) {
        int i = rowAt(x, y);
        if (i < 0) return false;                   
        int idx = scroll + i;
        if (idx >= rows(g).size()) return false;
        if (idx == sel[tab]) return false;          
        sel[tab] = idx;
        return true;
    }

    public boolean click(Game g, int x, int y) {
        int t = tabAt(x, y);
        if (t >= 0) {
            tab = t;
            scroll = 0;
            sel[tab] = Math.max(0, Math.min(rows(g).size() - 1, sel[tab]));
            Sfx.pick();
            return true;
        }
        int i = rowAt(x, y);
        if (i < 0) return insidePanel(x, y);     
        List<Row> rows = rows(g);
        int idx = scroll + i;
        if (idx >= rows.size()) return true;
        sel[tab] = idx;
        Row r = rows.get(idx);
        if (r.act == null || !r.enabled) {
            Sfx.error();
            return true;
        }
        r.act.run(g, g.input.isDown(KeyEvent.VK_SHIFT));
        return true;
    }
}
