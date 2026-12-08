package farm.ui;

import farm.core.Const;
import farm.core.Game;
import farm.audio.Sfx;
import farm.gfx.Sprites;
import farm.item.DeliveryBoard;
import farm.item.DeliveryOrder;

import java.awt.*;
import java.awt.event.KeyEvent;

// Bảng đơn hàng
public class DeliveryUi {
    private static final int PANEL_W = 980, PANEL_H = 570;
    private static final int PX = (Const.UI_W - PANEL_W) / 2, PY = (Const.UI_H - PANEL_H) / 2;
    private static final int BX = PX + 24, BY = PY + 84, BW = 578, BH = 392;
    private static final int CW = 170, CH = 176, GAP = 14, COLS = 3;
    private static final int DX = BX + BW + 14, DY = BY, DW = PANEL_W - 24 - (BW + 14) - 24, DH = BH;

    private static final Color WOOD = new Color(0x9C6B3C), WOOD_D = new Color(0x7A5230), WOOD_DD = new Color(0x5E3A22);
    private static final Color PAPER = new Color(0xF6E8C8), PAPER_ACC = new Color(0xC4E6A2), GREEN_D = new Color(0x3E8A2E);

    private int sel;

    public void open() { sel = Math.max(0, Math.min(DeliveryBoard.SLOTS - 1, sel)); }

    public boolean update(Game g) {
        if (g.input.cancel()) {
            g.closeBoard();
            return true;
        }
        int col = sel % COLS, row = sel / COLS;
        if (g.input.left() && col > 0) sel--;
        if (g.input.right() && col < COLS - 1) sel++;
        if (g.input.up() && row > 0) sel -= COLS;
        if (g.input.downKey() && row < DeliveryBoard.SLOTS / COLS - 1) sel += COLS;
        if (g.input.confirm()) primary(g);
        else if (g.input.anyPressed(KeyEvent.VK_X, KeyEvent.VK_DELETE)) decline(g);
        return true;
    }

    private void primary(Game g) {
        DeliveryOrder o = g.board.slot(sel);
        if (o == null) return;
        if (!o.accepted) {
            if (g.board.banned()) {
                Sfx.error();
                g.hud.toast("Bạn đang bị cấm nhận đơn thêm " + g.board.banDays() + " ngày!");
            } else if (g.board.accept(sel)) {
                Sfx.pick();
                g.hud.toast("Đã nhận đơn của " + o.client + " (" + o.deadlineText().toLowerCase() + ")");
            }
        } else if (g.board.canDeliver(g, o)) {
            g.board.begin(g, o);
            g.delivery.start(g, o);
        } else {
            Sfx.error();
            g.hud.toast("Bạn chưa đủ hàng để giao đơn này.");
        }
    }

    private void decline(Game g) {
        DeliveryOrder o = g.board.slot(sel);
        if (o == null || o.accepted) return;
        g.board.decline(sel);
        Sfx.error();
        g.hud.toast("Đã xoá đơn của " + o.client + ". Ô này sẽ có đơn mới sau 1 ngày.");
    }

    private Rectangle card(int i) {
        return new Rectangle(BX + (BW - (COLS * CW + (COLS - 1) * GAP)) / 2 + (i % COLS) * (CW + GAP),
                BY + (BH - (2 * CH + GAP)) / 2 + (i / COLS) * (CH + GAP), CW, CH);
    }

    private Rectangle mainBtn() { return new Rectangle(DX + DW - 220, DY + DH - 76, 190, 54); }
    private Rectangle trashBtn() { return new Rectangle(DX + 30, DY + DH - 76, 58, 54); }

    private int cardAt(int x, int y) {
        for (int i = 0; i < DeliveryBoard.SLOTS; i++) if (card(i).contains(x, y)) return i;
        return -1;
    }

    private boolean insidePanel(int x, int y) {
        return x >= PX && x <= PX + PANEL_W && y >= PY && y <= PY + PANEL_H;
    }

    public boolean click(Game g, int x, int y) {
        int i = cardAt(x, y);
        if (i >= 0) {
            sel = i;
            return true;
        }
        DeliveryOrder o = g.board.slot(sel);
        if (o != null && mainBtn().contains(x, y)) primary(g);
        else if (o != null && !o.accepted && trashBtn().contains(x, y)) decline(g);
        return insidePanel(x, y);
    }

    public void render(Graphics2D g, Game game) {
        DeliveryBoard b = game.board;
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRect(0, 0, Const.UI_W, Const.UI_H);
        Ui.panel(g, PX, PY, PANEL_W, PANEL_H);

        Ui.ink(g, "Bảng giao hàng", PX + 34, PY + 52, 30, Ui.BORDER_D);
        drawReputation(g, b);
        Ui.icon(g, Sprites.coinIcon(), PX + PANEL_W - 180, PY + 46, 3);
        Ui.ink(g, String.valueOf(game.inv.gold()), PX + PANEL_W - 155, PY + 56, 28, Ui.BORDER_D);

        g.setColor(WOOD_DD);
        g.fillRoundRect(BX - 3, BY - 3, BW + 6, BH + 6, 22, 22);
        g.setColor(WOOD);
        g.fillRoundRect(BX, BY, BW, BH, 20, 20);
        g.setColor(WOOD_D);
        for (int y = BY + 46; y < BY + BH - 10; y += 46) g.fillRect(BX + 6, y, BW - 12, 2);
        for (int i = 0; i < DeliveryBoard.SLOTS; i++) drawSlot(g, game, i, i == sel);

        drawDetail(g, game);
        String help = "[Mũi tên] Chọn   [E] Nhận / Giao hàng   [X] Xoá đơn   [Esc] Thoát     Đơn không nhận sau 2 ngày được làm mới.";
        Ui.ink(g, help, PX + 30, PY + PANEL_H - 26, 16, Ui.BORDER);
    }

    private void drawReputation(Graphics2D g, DeliveryBoard b) {
        int x = PX + 410, y = PY + 34, w = 260, h = 16, rep = b.reputation();
        Ui.ink(g, "Uy tín", x - 76, y + 15, 20, Ui.TEXT);
        Color c = rep >= DeliveryBoard.REP_LOW ? Ui.GREEN : rep >= DeliveryBoard.REP_BAN ? new Color(0xE0A020) : Ui.RED;
        Ui.bar(g, x, y, w, h, rep / 100.0, c);
        g.setColor(new Color(255, 255, 255, 170));
        g.fillRect(x + w * DeliveryBoard.REP_BAN / 100, y - 3, 2, h + 6);
        g.fillRect(x + w * DeliveryBoard.REP_LOW / 100, y - 3, 2, h + 6);
        Ui.ink(g, rep + "%", x + w + 14, y + 15, 20, c == Ui.GREEN ? GREEN_D : c);
        String st = b.banned() ? "Bị cấm nhận đơn: còn " + b.banDays() + " ngày"
                : rep < DeliveryBoard.REP_LOW ? "Uy tín thấp: chỉ còn " + DeliveryBoard.LOW_REP_SLOTS + " ô đơn" : "Uy tín tốt";
        Ui.ink(g, st, x, y + 40, 16, b.banned() ? Ui.RED : rep < DeliveryBoard.REP_LOW ? new Color(0xB07010) : Ui.BORDER);
    }

    private void drawSlot(Graphics2D g, Game game, int i, boolean on) {
        DeliveryBoard b = game.board;
        DeliveryOrder o = b.slot(i);
        Rectangle r = card(i);
        if (o == null) {
            g.setColor(new Color(0x6E4A2A));
            g.fillRoundRect(r.x, r.y, r.width, r.height, 14, 14);
            g.setColor(WOOD_DD);
            g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, new float[]{8, 6}, 0));
            g.drawRoundRect(r.x + 6, r.y + 6, r.width - 12, r.height - 12, 10, 10);
            g.setStroke(new BasicStroke(1));
            int cx = r.x + r.width / 2, cy = r.y + r.height / 2 - 14;
            if (i >= b.capacity()) {
                drawLock(g, cx, cy);
                Ui.inkCentered(g, "Uy tín thấp", cx, cy + 50, 16, new Color(0xC9A878));
            } else {
                drawClock(g, cx, cy);
                Ui.inkCentered(g, b.waitDays(i) > 0 ? "Đơn mới sau" : "Sắp có đơn", cx, cy + 46, 16, new Color(0xC9A878));
                Ui.inkCentered(g, b.waitDays(i) > 0 ? b.waitDays(i) + " ngày" : "mới", cx, cy + 66, 16, new Color(0xC9A878));
            }
        } else {
            g.setColor(new Color(0, 0, 0, 70));
            g.fillRoundRect(r.x + 3, r.y + 5, r.width, r.height, 10, 10);
            g.setColor(o.accepted ? PAPER_ACC : PAPER);
            g.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
            g.setColor(o.accepted ? GREEN_D : new Color(0xC9AE7C));
            g.setStroke(new BasicStroke(o.accepted ? 4 : 2));
            g.drawRoundRect(r.x + 1, r.y + 1, r.width - 2, r.height - 2, 10, 10);
            g.setStroke(new BasicStroke(1));
            drawNoteContent(g, game, o, r);
            g.setColor(new Color(0xD8342A));
            g.fillOval(r.x + r.width / 2 - 6, r.y - 4, 12, 12);
            g.setColor(new Color(255, 255, 255, 140));
            g.fillOval(r.x + r.width / 2 - 3, r.y - 1, 4, 4);
            if (o.accepted) {
                g.setColor(GREEN_D);
                g.fillOval(r.x + r.width - 30, r.y + 8, 22, 22);
                drawCheck(g, r.x + r.width - 19, r.y + 19);
            }
        }
        if (on) {
            g.setColor(Ui.GOLD);
            g.setStroke(new BasicStroke(4));
            g.drawRoundRect(r.x - 3, r.y - 3, r.width + 6, r.height + 6, 14, 14);
            g.setStroke(new BasicStroke(1));
        }
    }

    private void drawNoteContent(Graphics2D g, Game game, DeliveryOrder o, Rectangle r) {
        int y = r.y + 26;
        for (DeliveryOrder.Line l : o.lines) {
            Ui.icon(g, Sprites.productIcon(l.product), r.x + 28, y + 12, 2);
            String s = l.amount + " " + l.product.label;
            int size = Ui.width(g, s, 17) > r.width - 62 ? 14 : 17;
            Ui.ink(g, s, r.x + 48, y + 18, size, Ui.TEXT);
            y += 28;
        }
        int by = r.y + r.height - 46;
        drawCoin(g, r.x + 22, by + 4, 9);
        Ui.ink(g, String.valueOf(o.gold), r.x + 38, by + 11, 19, Ui.TEXT);
        drawStar(g, r.x + 22, by + 28, 10, new Color(0x4A9AE0));
        Ui.ink(g, String.valueOf(o.xp), r.x + 38, by + 34, 19, Ui.TEXT);
        String dl = o.accepted ? (o.urgent() ? "Hôm nay!" : o.daysLeft + " ngày") : o.days + " ngày";
        Ui.ink(g, dl, r.x + r.width - 12 - Ui.width(g, dl, 15), by + 34, 15, o.urgent() ? Ui.RED : Ui.BORDER_D);
    }

    private void drawDetail(Graphics2D g, Game game) {
        DeliveryBoard b = game.board;
        g.setColor(Ui.BORDER_D);
        g.fillRoundRect(DX - 2, DY - 2, DW + 4, DH + 4, 18, 18);
        g.setColor(new Color(0xF8EBCB));
        g.fillRoundRect(DX, DY, DW, DH, 16, 16);
        g.setColor(new Color(0xE0C99A));
        g.fillRoundRect(DX, DY, DW, 14, 14, 14);
        g.fillRoundRect(DX, DY + DH - 14, DW, 14, 14, 14);
        int cx = DX + DW / 2;
        DeliveryOrder o = b.slot(sel);
        if (o == null) {
            Ui.inkCentered(g, sel >= b.capacity() ? "Ô bị khoá" : "Ô trống", cx, DY + 120, 26, Ui.TEXT);
            String[] t = sel >= b.capacity()
                    ? new String[]{"Uy tín dưới " + DeliveryBoard.REP_LOW + "% nên chỉ còn", DeliveryBoard.LOW_REP_SLOTS + " ô đơn. Giao hàng đúng hạn", "để lấy lại uy tín."}
                    : new String[]{"Đơn mới sẽ xuất hiện ở ô này", b.waitDays(sel) > 0 ? "sau " + b.waitDays(sel) + " ngày." : "vào ngày mai."};
            for (int i = 0; i < t.length; i++) Ui.inkCentered(g, t[i], cx, DY + 170 + i * 28, 19, Ui.BORDER_D);
            return;
        }
        Ui.inkCentered(g, "Đơn hàng", cx, DY + 46, 22, Ui.TEXT);
        Ui.inkCentered(g, o.client, cx, DY + 74, 18, Ui.BORDER_D);
        int y = DY + 90;
        for (DeliveryOrder.Line l : o.lines) {
            int have = game.inv.count(l.product);
            boolean ok = have >= l.amount;
            g.setColor(new Color(0xEBD8AC));
            g.fillRoundRect(DX + 24, y, DW - 48, 44, 12, 12);
            Ui.icon(g, Sprites.productIcon(l.product), DX + 56, y + 22, 3);
            Ui.ink(g, l.product.label, DX + 86, y + 29, 20, Ui.TEXT);
            String cnt = Math.min(have, l.amount) + "/" + l.amount;
            Ui.ink(g, cnt, DX + DW - 38 - Ui.width(g, cnt, 22), y + 30, 22, ok ? GREEN_D : Ui.RED);
            y += 50;
        }
        int ry = DY + 256;
        drawCoin(g, DX + 44, ry, 11);
        Ui.ink(g, String.valueOf(o.gold), DX + 62, ry + 8, 22, Ui.TEXT);
        drawStar(g, DX + 150, ry, 12, new Color(0x4A9AE0));
        Ui.ink(g, String.valueOf(o.xp), DX + 170, ry + 8, 22, Ui.TEXT);
        Ui.ink(g, o.deadlineText(), DX + 30, ry + 32, 19, o.urgent() ? Ui.RED : Ui.BORDER_D);
        if (!o.accepted) Ui.ink(g, "Không nhận sẽ bị gỡ sau " + (DeliveryBoard.UNACCEPTED_DAYS - o.age) + " ngày", DX + 30, ry + 50, 14, Ui.BORDER);

        Rectangle mb = mainBtn();
        boolean can = o.accepted ? b.canDeliver(game, o) : !b.banned();
        String label = !o.accepted ? (b.banned() ? "Đang bị cấm" : "Nhận đơn") : can ? "Giao hàng" : "Thiếu hàng";
        Ui.pill(g, mb.x, mb.y, mb.width, mb.height, can ? Ui.GREEN : new Color(0xB0A080));
        Ui.inkCentered(g, label, mb.x + mb.width / 2, mb.y + 35, 24, can ? Color.WHITE : new Color(0xEFE6D0));
        if (!o.accepted) {
            Rectangle t = trashBtn();
            Ui.pill(g, t.x, t.y, t.width, t.height, new Color(0xD8483A));
            drawTrash(g, t.x + t.width / 2, t.y + t.height / 2);
        }
    }

    private void drawCoin(Graphics2D g, int cx, int cy, int r) {
        g.setColor(Ui.BORDER_D);
        g.fillOval(cx - r - 2, cy - r - 2, 2 * r + 4, 2 * r + 4);
        g.setColor(Ui.GOLD);
        g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
        g.setColor(new Color(0xFFE48A));
        g.fillOval(cx - r + 3, cy - r + 3, 2 * r - 6, 2 * r - 6);
        g.setColor(new Color(0xD89A10));
        g.fillRect(cx - 1, cy - r / 2, 3, r);
    }

    private void drawStar(Graphics2D g, int cx, int cy, int r, Color c) {
        int[] xs = new int[10], ys = new int[10];
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5, rr = i % 2 == 0 ? r : r * 0.45;
            xs[i] = cx + (int) Math.round(Math.cos(a) * rr);
            ys[i] = cy + (int) Math.round(Math.sin(a) * rr);
        }
        g.setColor(Ui.BORDER_D);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolygon(xs, ys, 10);
        g.setStroke(new BasicStroke(1));
        g.setColor(c);
        g.fillPolygon(xs, ys, 10);
    }

    private void drawCheck(Graphics2D g, int cx, int cy) {
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolyline(new int[]{cx - 6, cx - 2, cx + 6}, new int[]{cy, cy + 4, cy - 5}, 3);
        g.setStroke(new BasicStroke(1));
    }

    private void drawTrash(Graphics2D g, int cx, int cy) {
        g.setColor(Color.WHITE);
        g.fillRect(cx - 14, cy - 12, 28, 4);
        g.fillRect(cx - 5, cy - 16, 10, 5);
        g.fillPolygon(new int[]{cx - 11, cx + 11, cx + 8, cx - 8}, new int[]{cy - 6, cy - 6, cy + 14, cy + 14}, 4);
        g.setColor(new Color(0xD8483A));
        for (int dx = -4; dx <= 4; dx += 4) g.fillRect(cx + dx - 1, cy - 2, 2, 12);
    }

    private void drawClock(Graphics2D g, int cx, int cy) {
        g.setColor(new Color(0xC9A878));
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawOval(cx - 22, cy - 22, 44, 44);
        g.drawLine(cx, cy, cx, cy - 14);
        g.drawLine(cx, cy, cx + 10, cy + 5);
        g.setStroke(new BasicStroke(1));
    }

    private void drawLock(Graphics2D g, int cx, int cy) {
        g.setColor(new Color(0xC9A878));
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(cx - 12, cy - 26, 24, 28, 0, 180);
        g.setStroke(new BasicStroke(1));
        g.fillRoundRect(cx - 18, cy - 6, 36, 28, 8, 8);
        g.setColor(new Color(0x6E4A2A));
        g.fillOval(cx - 4, cy + 3, 8, 8);
    }
}
