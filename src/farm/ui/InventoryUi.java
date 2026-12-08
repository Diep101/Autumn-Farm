package farm.ui;

import farm.core.Actions;
import farm.core.Const;
import farm.core.Game;
import farm.audio.Sfx;
import farm.gfx.Sprites;
import farm.item.CropType;
import farm.item.Product;
import farm.item.Tool;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Giao diện túi đồ.
public class InventoryUi {
    private static final String[] TABS = {"Tất cả", "Hạt giống", "Vật phẩm"};
    private static final int COLS = 5, ROWS = 4;
    private static final int SLOT = 92, GAP = 10, STEP = SLOT + GAP;
    private static final int PANEL_W = 980, PANEL_H = 570;
    private static final int PANEL_X = (Const.UI_W - PANEL_W) / 2;
    private static final int PANEL_Y = (Const.UI_H - PANEL_H) / 2;
    private static final int GRID_X = PANEL_X + 28;
    private static final int GRID_Y = PANEL_Y + 120;
    private static final int GRID_W = COLS * SLOT + (COLS - 1) * GAP;
    private static final int GRID_H = ROWS * SLOT + (ROWS - 1) * GAP;
    private static final int DETAIL_X = GRID_X + GRID_W + 24;
    private static final int DETAIL_Y = GRID_Y;
    private static final int DETAIL_W = 400, DETAIL_H = GRID_H;
    private static final int ACTION_X = DETAIL_X + 18;
    private static final int ACTION_Y = DETAIL_Y + DETAIL_H - 74;
    private static final int ACTION_W = DETAIL_W - 36, ACTION_H = 48;
    private static final int TAB_X = GRID_X, TAB_Y = PANEL_Y + 58;
    private static final int TAB_W = 150, TAB_H = 38, TAB_STEP = 158;

    // Nông sản ăn được.
    private static final Set<Product> EDIBLE = EnumSet.of(
            Product.CARROT, Product.APPLE, Product.ORANGE, Product.TOMATO, Product.PUMPKIN);

    private enum Kind { SEED, PRODUCT, FEED }

    private static final class Slot {
        Kind kind;
        CropType crop;
        Product product;
        BufferedImage icon;
        String label = "";
        String status = "";
        String desc = "";
        String action = "";
        int count = -1;
        boolean equipped, edible, usable;
        Color statusColor = Ui.BORDER_D;
    }

    private final int[] sel = new int[TABS.length];
    private int tab;
    private int hover = -1;
    private boolean hoverAction;
    private String msg;
    private double msgT;

    public void open() {
        hover = -1;
        hoverAction = false;
        msg = null;
        msgT = 0;
        Sfx.openUi();
    }

    public void update(Game g, double dt) {
        if (msgT > 0) msgT -= dt;

        if (g.input.cancel() || g.input.pressed(KeyEvent.VK_I)) {
            g.state = Game.State.PLAY;
            Sfx.closeUi();
            return;
        }

        List<Slot> list = slots(g);
        int max = clampMax(list);

        if (g.input.pressed(KeyEvent.VK_TAB)) {
            int dir = g.input.isDown(KeyEvent.VK_SHIFT) ? -1 : 1;
            tab = Math.floorMod(tab + dir, TABS.length);
            msg = null;
            msgT = 0;
            list = slots(g);
            max = clampMax(list);
            Sfx.pick();
        }

        Point m = g.toUi(g.input.mouseX(), g.input.mouseY());
        hover = m == null ? -1 : slotAt(m.x, m.y);
        if (hover >= max) hover = -1;
        hoverAction = m != null && actionHit(m.x, m.y);

        if (g.input.clicked() && m != null) {
            int t = tabAt(m.x, m.y);
            if (t >= 0) {
                if (t != tab) {
                    tab = t;
                    msg = null;
                    msgT = 0;
                    hover = -1;
                    list = slots(g);
                    max = clampMax(list);
                    Sfx.pick();
                }
            } else if (actionHit(m.x, m.y)) {
                use(g, list);
            } else {
                int s = slotAt(m.x, m.y);
                if (s >= 0 && s < max) {
                    sel[tab] = s;
                    Sfx.pick();
                } else if (!insidePanel(m.x, m.y)) {
                    g.state = Game.State.PLAY;
                    return;
                }
            }
        }

        if (g.input.up()) sel[tab] = Math.max(0, sel[tab] - COLS);
        if (g.input.downKey()) sel[tab] = Math.min(Math.max(0, max - 1), sel[tab] + COLS);
        if (g.input.left()) sel[tab] = Math.max(0, sel[tab] - 1);
        if (g.input.right()) sel[tab] = Math.min(Math.max(0, max - 1), sel[tab] + 1);

        if (g.input.confirm()) use(g, list);
    }

    private int clampMax(List<Slot> list) {
        int max = Math.min(list.size(), COLS * ROWS);
        sel[tab] = Math.max(0, Math.min(Math.max(0, max - 1), sel[tab]));
        return max;
    }

    private void use(Game g, List<Slot> list) {
        if (list.isEmpty()) return;
        Slot s = list.get(Math.min(sel[tab], list.size() - 1));
        switch (s.kind) {
            case SEED:
                g.seed = s.crop;
                g.tool = Tool.SEED;
                Sfx.plant();
                flash("Đang cầm " + s.crop.seedName().toLowerCase() + ".");
                break;
            case PRODUCT:
                if (s.edible && s.count > 0) {
                    int[] before = new int[Product.values().length];
                    for (Product p : EDIBLE) before[p.ordinal()] = g.inv.count(p);
                    Actions.eat(g);
                    for (Product p : EDIBLE) {
                        if (g.inv.count(p) < before[p.ordinal()]) {
                            flash("Đã ăn " + p.label.toLowerCase() + " để hồi thể lực.");
                            return;
                        }
                    }
                    flash("Không ăn được lúc này (đang no hoặc hết món ăn).");
                } else if (!s.edible) {
                    Sfx.error();
                    flash(s.product.label + " không ăn được - chỉ bán hoặc giao nhiệm vụ.");
                } else {
                    Sfx.error();
                    flash("Không có " + s.product.label.toLowerCase() + " trong túi.");
                }
                break;
            case FEED:
                Sfx.error();
                flash("Thức ăn dùng ở chuồng: đứng gần vật nuôi rồi bấm E.");
                break;
        }
    }

    private void flash(String s) {
        msg = s;
        msgT = 2.6;
    }

    private List<Slot> slots(Game g) {
        List<Slot> out = new ArrayList<>();
        if (tab == 0 || tab == 1) {
            for (CropType c : CropType.values()) if (g.inv.seeds(c) > 0) out.add(seedSlot(g, c));
        }
        if (tab == 0 || tab == 2) {
            for (Product p : Product.values()) if (g.inv.count(p) > 0) out.add(productSlot(g, p));
            if (g.inv.feed() > 0) out.add(feedSlot(g));
        }
        return out;
    }

    private Slot seedSlot(Game g, CropType c) {
        Slot s = new Slot();
        s.kind = Kind.SEED;
        s.crop = c;
        s.icon = Sprites.seedIcon(c);
        s.label = c.label;
        s.count = g.inv.seeds(c);
        s.equipped = g.tool == Tool.SEED && g.seed == c;
        boolean locked = g.level.level() < c.reqLevel;
        String tail = locked ? "cần cấp " + c.reqLevel : "sẵn sàng gieo";
        s.status = "Đang có " + s.count + " · " + tail;
        s.statusColor = locked ? Ui.RED : Ui.BORDER_D;
        s.desc = c.tree
                ? "Cây ăn quả trồng trong vườn cây. Lớn sau " + c.growDays + " ngày, rồi cho quả mỗi "
                + c.regrowDays + " ngày. Quả bán " + c.product.price + " vàng."
                : "Chín sau " + c.growDays + " ngày tưới. Thu hoạch +" + c.xp + " XP, bán "
                + c.product.price + " vàng.";
        if (locked) s.desc += " Cần đạt cấp " + c.reqLevel + " mới gieo được.";
        s.action = s.equipped ? "Đang cầm loại này" : "Chọn để trồng";
        s.usable = true;
        return s;
    }

    private Slot productSlot(Game g, Product p) {
        Slot s = new Slot();
        s.kind = Kind.PRODUCT;
        s.product = p;
        s.icon = Sprites.productIcon(p);
        s.label = p.label;
        s.count = g.inv.count(p);
        s.edible = EDIBLE.contains(p);
        s.status = "Đang có " + s.count + " · bán " + p.price + " vàng / cái";
        s.desc = p.isFish()
                ? "Cá câu được ở hồ. Bán ở cửa hàng được " + p.price + " vàng mỗi con."
                : "Bán ở cửa hàng được " + p.price + " vàng mỗi cái, dùng để giao nhiệm vụ cho dân làng.";
        if (s.edible) s.desc += " Ăn được để hồi thể lực (game tự chọn món rẻ nhất đang có).";
        else s.desc += " Không ăn được.";
        s.usable = s.edible;
        s.action = s.usable ? "Ăn nông sản" : "Chỉ để bán";
        if (!s.usable) s.statusColor = new Color(0x9A8A70);
        return s;
    }

    private Slot feedSlot(Game g) {
        Slot s = new Slot();
        s.kind = Kind.FEED;
        s.icon = Sprites.feedIcon();
        s.label = "Thức ăn gia súc";
        s.count = g.inv.feed();
        s.status = "Đang có " + s.count + " phần";
        s.desc = "Cho gà, cừu, bò ăn mỗi ngày. Đứng gần chuồng rồi bấm E - mỗi con ăn 1 phần.";
        s.action = "Dùng ở chuồng vật nuôi";
        s.usable = false;
        s.statusColor = new Color(0x9A8A70);
        return s;
    }

    public void render(Graphics2D g, Game game) {
        List<Slot> list = slots(game);
        int idx = clampSel(list);

        g.setColor(new Color(0, 0, 0, 130));
        g.fillRect(0, 0, Const.UI_W, Const.UI_H);
        Ui.panel(g, PANEL_X, PANEL_Y, PANEL_W, PANEL_H);

        drawHeader(g, game);
        drawTabs(g);
        drawGrid(g, list, idx);
        drawDetail(g, list, idx);
        drawFooter(g);
    }

    private int clampSel(List<Slot> list) {
        int max = Math.min(list.size(), COLS * ROWS);
        sel[tab] = Math.max(0, Math.min(Math.max(0, max - 1), sel[tab]));
        return sel[tab];
    }

    private void drawHeader(Graphics2D g, Game game) {
        Ui.ink(g, "TÚI ĐỒ", GRID_X, PANEL_Y + 44, 30, Ui.BORDER_D);

        int right = PANEL_X + PANEL_W - 28;
        int base = PANEL_Y + 44;

        String lv = "Cấp " + game.level.level();
        right -= Ui.width(g, lv, 20);
        Ui.ink(g, lv, right, base, 20, Ui.BORDER_D);
        right -= 26;

        String gold = String.valueOf(game.inv.gold());
        right -= Ui.width(g, gold, 26);
        Ui.ink(g, gold, right, base, 26, new Color(0xB07A0A));
        right -= 12;
        Ui.icon(g, Sprites.coinIcon(), right - 18, base - 8, 3);
        right -= 54;

        int max = game.player.maxEnergy(game.level.level());
        String energy = (int) game.player.energy + " / " + max;
        right -= Ui.width(g, energy, 20);
        Ui.ink(g, energy, right, base, 20, Ui.TEXT);
        right -= 12;
        Ui.heart(g, right - 12, base - 8, 11);
    }

    private void drawTabs(Graphics2D g) {
        for (int i = 0; i < TABS.length; i++) {
            boolean on = i == tab;
            int x = TAB_X + i * TAB_STEP;
            Ui.pill(g, x, TAB_Y, TAB_W, TAB_H, on ? Ui.GREEN : new Color(0xD8C08C));
            Ui.centered(g, TABS[i], x + TAB_W / 2, TAB_Y + 26, 20, on ? Color.WHITE : Ui.TEXT);
        }
    }

    private void drawGrid(Graphics2D g, List<Slot> list, int idx) {
        if (list.isEmpty()) {
            Ui.inkCentered(g, tab == 0 ? "Túi đồ đang trống" : "Mục này đang trống",
                    GRID_X + GRID_W / 2, GRID_Y + GRID_H / 2, 22, Ui.BORDER);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            int x = GRID_X + (i % COLS) * STEP;
            int y = GRID_Y + (i / COLS) * STEP;
            boolean on = i == idx;
            boolean hov = i == hover;
            g.setColor(on ? new Color(0xFFF3D0) : hov ? new Color(0xF7E7C2) : new Color(0xE9D7AE));
            g.fillRoundRect(x, y, SLOT, SLOT, 14, 14);
            g.setColor(on ? Ui.GOLD : hov ? Ui.BORDER : new Color(0xCDB68C));
            g.setStroke(new BasicStroke(on ? 3 : 2));
            g.drawRoundRect(x + 1, y + 1, SLOT - 2, SLOT - 2, 14, 14);
            g.setStroke(new BasicStroke(1));

            Slot s = list.get(i);
            Ui.icon(g, s.icon, x + SLOT / 2, y + 42, 4);

            if (s.count >= 0) {
                int bx = x + SLOT - 40, by = y + SLOT - 30;
                Ui.pill(g, bx, by, 36, 24, Ui.GREEN);
                Ui.inkCentered(g, String.valueOf(s.count), bx + 18, by + 18, 15, Color.WHITE);
            }
            if (s.equipped) {
                g.setColor(Ui.GOLD);
                g.fillOval(x + 10, y + 10, 18, 18);
                g.setColor(Ui.BORDER_D);
                g.setStroke(new BasicStroke(2));
                g.drawOval(x + 10, y + 10, 18, 18);
                g.setStroke(new BasicStroke(1));
                g.fillOval(x + 16, y + 16, 6, 6);
            }
        }
    }

    private void drawDetail(Graphics2D g, List<Slot> list, int idx) {
        g.setColor(new Color(0xE7D3A8));
        g.fillRoundRect(DETAIL_X, DETAIL_Y, DETAIL_W, DETAIL_H, 18, 18);
        g.setColor(Ui.BORDER);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(DETAIL_X, DETAIL_Y, DETAIL_W, DETAIL_H, 18, 18);
        g.setStroke(new BasicStroke(1));

        if (list.isEmpty()) {
            Ui.inkCentered(g, "Thu hoạch hoặc mua thêm ở cửa hàng.",
                    DETAIL_X + DETAIL_W / 2, DETAIL_Y + 170, 18, Ui.BORDER);
            return;
        }
        Slot s = list.get(idx);
        int cx = DETAIL_X + DETAIL_W / 2;

        Ui.icon(g, s.icon, cx, DETAIL_Y + 64, 7);

        Ui.inkCentered(g, s.label, cx, DETAIL_Y + 132, 24, Ui.BORDER_D);
        Ui.inkCentered(g, s.status, cx, DETAIL_Y + 160, 18, s.statusColor);

        g.setColor(new Color(0xC3A87C));
        g.fillRect(DETAIL_X + 26, DETAIL_Y + 176, DETAIL_W - 52, 2);

        wrap(g, s.desc, DETAIL_X + 24, DETAIL_Y + 206, DETAIL_W - 48, 17, 24, 4, Ui.TEXT);

        if (msg != null && msgT > 0) {
            Ui.inkCentered(g, msg, cx, ACTION_Y - 12, 17, new Color(0x9A4A12));
        }

        Color fill = s.usable ? (hoverAction ? new Color(0x66B54A) : Ui.GREEN) : new Color(0xB9A88A);
        Ui.pill(g, ACTION_X, ACTION_Y, ACTION_W, ACTION_H, fill);
        Ui.inkCentered(g, s.action, cx, ACTION_Y + 31, 18, Color.WHITE);
    }

    private void drawFooter(Graphics2D g) {
        Ui.ink(g, "[WASD / Mũi tên] Chọn   [E / Enter] Dùng   [Tab] Đổi mục   [Esc / I] Đóng túi đồ",
                GRID_X, PANEL_Y + PANEL_H - 18, 16, Ui.BORDER);
    }

    private void wrap(Graphics2D g, String s, int x, int y, int maxW, int size, int lineH,
                      int maxLines, Color c) {
        StringBuilder line = new StringBuilder();
        int n = 0;
        for (String word : s.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (Ui.width(g, test, size) > maxW && line.length() > 0) {
                if (n == maxLines - 1) {
                    Ui.ink(g, line + "...", x, y + n * lineH, size, c);
                    return;
                }
                Ui.ink(g, line.toString(), x, y + n * lineH, size, c);
                n++;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) Ui.ink(g, line.toString(), x, y + n * lineH, size, c);
    }

    private int tabAt(int x, int y) {
        if (y < TAB_Y || y > TAB_Y + TAB_H) return -1;
        for (int i = 0; i < TABS.length; i++) {
            int tx = TAB_X + i * TAB_STEP;
            if (x >= tx && x <= tx + TAB_W) return i;
        }
        return -1;
    }

    private int slotAt(int x, int y) {
        for (int i = 0; i < COLS * ROWS; i++) {
            int sx = GRID_X + (i % COLS) * STEP;
            int sy = GRID_Y + (i / COLS) * STEP;
            if (x >= sx && x <= sx + SLOT && y >= sy && y <= sy + SLOT) return i;
        }
        return -1;
    }

    private boolean actionHit(int x, int y) {
        return x >= ACTION_X && x <= ACTION_X + ACTION_W && y >= ACTION_Y && y <= ACTION_Y + ACTION_H;
    }

    private boolean insidePanel(int x, int y) {
        return x >= PANEL_X && x <= PANEL_X + PANEL_W && y >= PANEL_Y && y <= PANEL_Y + PANEL_H;
    }
}
