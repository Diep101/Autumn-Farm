package farm.ui;

import farm.core.Const;
import farm.core.Game;
import farm.core.Weather;
import farm.entity.Npc;
import farm.gfx.DeliverySprites;
import farm.gfx.Sprites;
import farm.item.CropType;
import farm.item.DeliveryOrder;
import farm.item.LevelSystem;
import farm.item.Tool;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// Giao diện trong game.
public class Hud {
    private static final class Toast {
        String text;
        double life;
    }

    private final List<Toast> toasts = new ArrayList<>();
    private double banner;
    private int bannerLevel;
    private Graphics2D meter; 
    public boolean showHelp;

    // Menu nhiệm vụ.
    private boolean questOpen;
    private double questT; 
    private static final int QUEST_W = 300;
    private static final int QUEST_Y = 196;
    private static final int QUEST_TOP = 58;
    private static final int CARD_H = 104, CARD_GAP = 10;
    private static final int HEADER_H = 34;
    private static final int VIEW_MAX = 290;
    private static final int HANDLE_W = 34, HANDLE_H = 78;
    private static final int HANDLE_Y = QUEST_Y + 24;
    private double questScroll;
    private boolean questDrag; 
    private int questDragY;

    public void toast(String s) {
        for (Toast t : toasts) {
            if (t.text.equals(s)) {
                t.life = Math.max(t.life, 2.6);
                return;
            }
        }
        Toast t = new Toast();
        t.text = s;
        t.life = 3.4;
        toasts.add(t);
        if (toasts.size() > 4) toasts.remove(0);
    }

    public void levelUp(int lv) {
        banner = 3.2;
        bannerLevel = lv;
    }

    public void update(double dt) {
        for (int i = toasts.size() - 1; i >= 0; i--) {
            toasts.get(i).life -= dt;
            if (toasts.get(i).life <= 0) toasts.remove(i);
        }
        if (banner > 0) banner -= dt;
        double target = questOpen ? 1 : 0;
        questT += Math.signum(target - questT)*Math.min(Math.abs(target - questT), dt*5.5);
    }

    public void toggleQuestMenu() { questOpen = !questOpen; }
    public void openQuestMenu() { questOpen = true; }

    public void render(Graphics2D g, Game game) {
        renderStatus(g, game);
        renderClock(g, game);
        boolean modal = game.state == Game.State.DIALOGUE || game.state == Game.State.SHOP
                || game.state == Game.State.INVENTORY || game.state == Game.State.BOARD;
        if (!modal) {
            renderQuests(g, game);
            renderToolbar(g, game);
        }
        String prompt = game.nearbyPrompt();
        promptShown = false;
        if (prompt != null && game.state == Game.State.PLAY) {
            String s = "[E]  " + prompt;
            int w = Ui.width(g, s, 24) + 44;
            int x = Const.UI_W / 2 - w / 2, y = Const.UI_H - 190;
            promptShown = true;
            promptX = x;
            promptY = y;
            promptWd = w;
            Ui.pill(g, x, y, w, 44, new Color(0xFFF3D6));
            Ui.ink(g, s, x + 22, y + 30, 24, Ui.TEXT);
        }
        int ty = 150;
        for (Toast t : toasts) {
            float a = (float) Math.min(1, t.life / 0.6);
            int w = Ui.width(g, t.text, 22) + 40;
            int x = Const.UI_W / 2 - w / 2;
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            Ui.pill(g, x, ty, w, 38, new Color(0x4A2E1A));
            Ui.ink(g, t.text, x + 20, ty + 26, 22, Ui.TEXT_L);
            g.setComposite(old);
            ty += 46;
        }
        if (banner > 0) renderBanner(g);
        if (showHelp) renderHelp(g);
    }

    private void renderStatus(Graphics2D g, Game game) {
        LevelSystem lv = game.level;
        Ui.circle(g, 72, 76, 46, false);
        Ui.icon(g, Sprites.toolIcon(game.tool), 72, 76, 5);

        int max = game.player.maxEnergy(lv.level());
        double e = Math.max(0, game.player.energy);
        Ui.bar(g, 158, 40, 250, 24, e / max, Ui.RED);
        Ui.heart(g, 140, 50, 13);
        Ui.centered(g, (int) e + " / " + max, 158 + 125, 59, 18, Color.WHITE);

        Ui.icon(g, Sprites.coinIcon(), 146, 96, 3);
        Ui.text(g, String.valueOf(game.inv.gold()), 172, 108, 28, new Color(0xFFE070));

        Ui.text(g, "Cấp " + lv.level(), 130, 148, 22, Ui.TEXT_L);
        double frac = lv.maxed() ? 1 : lv.xp() / (double) lv.xpToNext();
        Ui.bar(g, 214, 132, 194, 14, frac, Ui.GREEN);
        String xs = lv.maxed() ? "MAX" : lv.xp() + "/" + lv.xpToNext();
        Ui.text(g, xs, 420, 146, 16, Ui.TEXT_L);
    }

    private void renderClock(Graphics2D g, Game game) {
        int w = 292, h = 96, x = Const.UI_W - w - 24, y = 22;
        Ui.panel(g, x, y, w, h);
        double hr = game.clock.hour() % 24;
        boolean day = hr >= 6 && hr < 18.5;
        int cx = x + 46, cy = y + 48;
        if (day) {
            g.setColor(new Color(0xF2B824));
            g.fillOval(cx - 15, cy - 15, 30, 30);
            g.setStroke(new BasicStroke(3));
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                g.drawLine((int) (cx + Math.cos(a) * 20), (int) (cy + Math.sin(a) * 20), (int) (cx + Math.cos(a) * 26), (int) (cy + Math.sin(a) * 26));
            }
            g.setStroke(new BasicStroke(1));
        } else {
            g.setColor(new Color(0xE8E4C8));
            g.fillOval(cx - 15, cy - 15, 30, 30);
            g.setColor(Ui.PANEL);
            g.fillOval(cx - 6, cy - 19, 28, 28);
        }
        Ui.ink(g, "Ngày " + game.clock.day(), x + 92, y + 40, 24, Ui.TEXT);
        Ui.ink(g, game.clock.timeString(), x + 92, y + 76, 34, Ui.BORDER_D);
        String wt = game.weather == Weather.RAINY ? "Mưa" : "Nắng";
        Ui.ink(g, wt, x + w - 16 - Ui.width(g, wt, 20), y + 40, 20, game.weather == Weather.RAINY ? new Color(0x3A7AC0) : new Color(0xC8801A));
    }

    private List<Npc> activeQuests(Game game) {
        List<Npc> out = new ArrayList<>();
        for( Npc n : game.world.npcs) if (n.quest != null && n.accepted) out.add(n);
        return out;
    }

    private static boolean done(Game game, Npc n){
        return game.inv.count(n.quest.product) >= n.quest.amount;
    }

    private int contentH(Game game) { 
        int v = activeQuests(game).size(), o = game.board.accepted().size();
        int h = v*(CARD_H + CARD_GAP);
        if(o>0) h+= HEADER_H + o*(CARD_H + CARD_GAP);
        return Math.max(0, h-CARD_GAP);
    }

    private int viewH(Game game) { return contentH(game) == 0 ? 120 : Math.min(contentH(game), VIEW_MAX); }

    private int questPanelH(Game game) { return QUEST_TOP + viewH(game) + 20; }

    private double maxScroll(Game game) { return Math.max(0, contentH(game) - viewH(game)); }

    private void clampScroll(Game game) {
        questScroll = Math.max(0, Math.min(maxScroll(game), questScroll));
    }

    private double ease(){ return 1 - Math.pow(1 - questT, 3); }

    private int drawerRight() { return (int)Math.round(ease()*QUEST_W); } 

    private Rectangle questView(Game game) {
        return new Rectangle(drawerRight() - QUEST_W - 6 + 16, QUEST_Y + QUEST_TOP, QUEST_W - 32, viewH(game));
    }  

    private void renderQuests(Graphics2D g, Game game) {
        List<Npc> quests = activeQuests(game);
        List<DeliveryOrder> orders = game.board.accepted();
        int rows = quests.size() + orders.size();
        int right = drawerRight();
        clampScroll(game);
        
        if(right > 6) {
            int x= right - QUEST_W -6;
            Ui.panel(g, x, QUEST_Y, QUEST_W, questPanelH(game));
            Ui.ink(g, "Nhiệm vụ", x+26, QUEST_Y + 40, 24, Ui.RED);
            Ui.ink(g, "[J] đóng", x + QUEST_W - 26 -Ui.width(g, "[J] đóng", 15), QUEST_Y + 38, 15, Ui.BORDER);
            Rectangle v =questView(game);
            Shape oldClip = g.getClip();
            g.clipRect(v.x, v.y, v.width, v.height);
            if(rows == 0) {
                Ui.ink(g, "Chưa có nhiệm vụ nào.", v.x + 10, v.y + 34, 19, Ui.TEXT);
                Ui.ink(g, "Hãy nói chuyện với dân làng", v.x+10, v.y+70, 16, Ui.BORDER);
                Ui.ink(g, "có dấu \"!\" trên đầu, hoặc nhận", v.x + 10, v.y + 96, 16, Ui.BORDER);
                Ui.ink(g, "đơn ở sạp giao hàng.", v.x+10, v.y+120-2, 16, Ui.BORDER);
            }
            int cw = v.width -12;
            int cy = v.y - (int) Math.round(questScroll);

            for(Npc n: quests) {
                if( cy + CARD_H >= v.y && cy <= v.y + v.height) drawQuestCard(g, game, n, v.x, cy, cw);
                cy += CARD_H + CARD_GAP;
            }
            if(!orders.isEmpty()) {
                if(cy+HEADER_H >=v.y && cy<=v.y + v.height) drawOrderHeader(g, v.x, cy, cw, orders.size());
                cy+= HEADER_H;
                for(DeliveryOrder o: orders) {
                    if(cy+CARD_H >=v.y && cy<= v.y +v.height) drawOrderCard(g, game, o, v.x, cy, cw);
                    cy+= CARD_H + CARD_GAP;
                }
            }
            g.setClip(oldClip);
            double max= maxScroll(game);
            if(max >0) {
                int tx= v.x + v.width -6, th= Math.max(26, (int) (v.height *(double)v.height/contentH(game)));
                int ty= v.y + (int) ((v.height - th)*(questScroll/max));
                g.setColor(new Color(0xD8C08C));
                g.fillRoundRect(tx, v.y, 6, v.height, 6, 6);
                g.setColor(questDrag ? Ui.BORDER_D : Ui.BORDER);
                g.fillRoundRect(tx, ty, 6, th, 6, 6);
            }
        }
        boolean ready  = false;
        for(Npc n : quests) ready |= done(game, n);
        for(DeliveryOrder o: orders) ready |= game.board.canDeliver(game, o); 
        int x0 = right - 6, w = HANDLE_W + 6, y0 = HANDLE_Y;
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRoundRect(x0 + 3, y0 + 4, w, HANDLE_H, 18, 18);
        g.setColor(Ui.BORDER_D);
        g.fillRoundRect(x0 - 2, y0 - 2, w + 4, HANDLE_H + 4, 20, 20);
        g.setColor(Ui.BORDER);
        g.fillRoundRect(x0, y0, w, HANDLE_H, 16, 16);
        g.setColor(new Color(0xE6CF9C));
        g.fillRoundRect(x0 + 3, y0 + 3, w - 6, HANDLE_H - 6, 13, 13);
        g.setColor(new Color(0xD3B97F));
        g.fillRoundRect(x0 + 3, y0 + HANDLE_H - 16, w - 6, 13, 10, 10);
        g.setColor(new Color(255, 255, 255, 90));
        g.fillRoundRect(x0 + 7, y0 + 6, w - 14, 6, 6, 6);

        Object aa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int cx = x0 + w/2 +1, ay = y0 + HANDLE_H/2;
        int dir = questOpen ? -1 : 1;
        Polygon arrow = new Polygon(new int[]{cx - 6 * dir, cx - 6 * dir, cx + 7 * dir}, new int[]{ay - 11, ay + 11, ay}, 3);
        g.setColor(Ui.BORDER);
        g.fillPolygon(arrow);
        g.setColor(Ui.BORDER_D);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawPolygon(arrow);
        g.setStroke(new BasicStroke(1));
        g.setColor(new Color(255, 255, 255, 110));
        g.fillOval(cx -4*dir - 2, ay - 6, 5, 5);

        if(rows >0) {
            String num = rows > 99 ? "99+" : String.valueOf(rows);
            int r=12, bx= x0+w-3, by=y0+3;
            g.setColor(new Color(0, 0, 0, 70));
            g.fillOval(bx-r+1, by-r+3, r*2, r*2);
            g.setColor(Ui.BORDER_D);
            g.fillOval(bx-r-2, by-r-2, r*2+4, r*2+4);
            g.setColor(ready ? Ui.GREEN : Ui.RED);
            g.fillOval(bx-r, by-r, r*2, r*2);
            g.setColor(new Color(255, 255, 255, 90));
            g.fillOval(bx-r+4, by-r+3, r, r/2);
            Ui.inkCentered(g, num, bx, by+6, num.length() > 1 ? 14:17, Color.WHITE);
        }
        if(aa != null) g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa);
    }

    private void drawQuestCard(Graphics2D g, Game game, Npc n, int x, int y, int w) {
       int have = Math.min(game.inv.count(n.quest.product), n.quest.amount);
        boolean ok = done(game, n);
        g.setColor(ok ? new Color(0xDDEFC4) : new Color(0xE9D7AE));
        g.fillRoundRect(x, y, w, CARD_H, 14, 14);
        Ui.ink(g, n.name, x + 14, y + 24, 16, Ui.BORDER_D);
        Ui.ink(g, n.quest.text(), x + 14, y + 52, 19, Ui.TEXT);
        String cnt = have + "/" + n.quest.amount;
        Ui.ink(g, cnt, x + w - 14 - Ui.width(g, cnt, 17), y + 24, 17, ok ? Ui.GREEN : Ui.TEXT);
        Ui.bar(g, x + 17, y + 67, w - 34, 8, have / (double) n.quest.amount, Ui.GREEN);
        String rw = ok ? "Sẵn sàng giao!" : "+" + n.quest.gold + "g  +" + n.quest.xp + " XP";
        Ui.ink(g, rw, x + w - 14 - Ui.width(g, rw, 14), y + 96, 14, ok ? Ui.GREEN : Ui.BORDER);
    }
    private void drawOrderHeader(Graphics2D g, int x, int y, int w, int n){
        Ui.icon(g, DeliverySprites.boardIcon(), x+14, y+16, 2);
        Ui.ink(g, "Đơn giao hàng (" + n + ")", x+34, y+23, 17, Ui.BORDER_D);
        g.setColor(Ui.BORDER);
        g.fillRect(x+4, y+HEADER_H-5, w-8, 2);
    }    

    private void drawOrderCard(Graphics2D g, Game game, DeliveryOrder o, int x, int y, int w){
        int have = 0;
        for (DeliveryOrder.Line l : o.lines) have += Math.min(game.inv.count(l.product), l.amount);
        boolean ok = game.board.canDeliver(game, o);
        g.setColor(ok ? new Color(0xDDEFC4) : new Color(0xCFE6B0));
        g.fillRoundRect(x, y, w, CARD_H, 14, 14);
        g.setColor(Ui.GREEN);
        g.fillRoundRect(x, y+10, 5, CARD_H-20, 4, 4);
        Ui.ink(g, o.client, x+14, y+24, 16, Ui.BORDER_D);
        int ix = x + 26;
        int seg = (w - 20) / Math.max(1, o.lines.size());
        for (DeliveryOrder.Line l : o.lines) {
            Ui.icon(g, Sprites.productIcon(l.product), ix, y + 46, 2);
            Ui.ink(g, "x" + l.amount, ix + 16, y + 52, 16, game.inv.count(l.product) >= l.amount ? Ui.GREEN : Ui.TEXT);
            ix += seg;
        }
        String cnt = have + "/" + o.totalAmount();
        Ui.ink(g, cnt, x+w-14-Ui.width(g, cnt, 17), y+24, 17, ok? Ui.GREEN : Ui.TEXT);
        Ui.bar(g, x+17, y+67, w-34, 8, have / (double) o.totalAmount(), Ui.GREEN);
        Ui.ink(g, o.deadlineText(), x + 14, y + 96, 14, o.urgent() ? Ui.RED : Ui.BORDER);
        String rw = ok ? "Giao ở sạp!" : "+" + o.gold + "g +" + o.xp + "XP";
        Ui.ink(g, rw, x + w - 14 - Ui.width(g, rw, 14), y + 96, 14, ok ? Ui.GREEN : Ui.BORDER);
    }

    public boolean clickQuestMenu(Game game, int x, int y) {
        int right = drawerRight();
        if( x >= right -6 && x<=right + HANDLE_W && y>=HANDLE_Y && y<= HANDLE_Y + HANDLE_H) {
            toggleQuestMenu();
            return true;
        }
        return inDrawer(game, x, y);
    }

    private boolean inDrawer(Game game, int x, int y) {
        int right= drawerRight();
        return right >6 && x<=right && y>= QUEST_Y && y <= QUEST_Y + questPanelH(game);
    }

    public boolean scrollQuestMenu(Game game, int x, int y, int wheelRotation) {
        if(!inDrawer(game, x, y)) return false;
        questScroll += wheelRotation *40;
        clampScroll(game);
        return true;
    }

    public void dragQuestMenu(Game game, Point ui, boolean pressedNow, boolean down) {
        if(!down) {
            questDrag= false;
            return ;
        }
        if(ui == null ) return ;
        if(pressedNow) {
            questDrag = questView(game).contains(ui.x, ui.y) && maxScroll(game)>0;
            questDragY = ui.y;
        } else if(questDrag) {
            questScroll -= ui.y - questDragY;
            questDragY = ui.y;
            clampScroll(game);
        }
    }

    private void renderToolbar(Graphics2D g, Game game) {
        Tool[] tools = Tool.values();
        int gap = toolGap, r = toolR, y = toolY;
        int x0 = Const.UI_W / 2 - gap * (tools.length - 1) / 2;
        for (int i = 0; i < tools.length; i++) {
            int cx = x0 + i * gap;
            boolean sel = tools[i] == game.tool;
            Ui.circle(g, cx, y, r, sel);
            if (tools[i] == Tool.SEED) {
                Ui.icon(g, Sprites.seedIcon(game.seed), cx, y - 2, 4);
                int n = game.inv.seeds(game.seed);
                Ui.pill(g, cx + 10, y + 8, 34, 24, n > 0 ? Ui.GREEN : Ui.RED);
                Ui.centered(g, String.valueOf(n), cx + 27, y + 26, 16, Color.WHITE);
            } else {
                Ui.icon(g, Sprites.toolIcon(tools[i]), cx, y - 1, 4);
            }
            Ui.centered(g, String.valueOf(i + 1), cx, y + r + 22, 16, sel ? new Color(0xFFE070) : Ui.TEXT_L);
        }
        int bx = bagX();
        Ui.circle(g, bx, y, r, bagHover);
        Ui.icon(g, Sprites.bagIcon(), bx, y - 1, 4);
        Ui.centered(g, "I", bx, y + r + 22, 16, bagHover ? new Color(0xFFE070) : Ui.TEXT_L);
        if (game.tool == Tool.SEED) {
            CropType c = game.seed;
            String s = c.seedName() + "   [Tab/Q] đổi loại   [I] mở túi đồ";
            int w = Ui.width(g, s, 20) + 36;
            int x = Const.UI_W / 2 - w / 2, py = y - r - 58;
            Ui.pill(g, x, py, w, 36, new Color(0x4A2E1A));
            Ui.ink(g, s, x + 18, py + 25, 20, Ui.TEXT_L);
        }
    }

    private void renderBanner(Graphics2D g) {
        double t = 3.2 - banner;
        double s = t < 0.3 ? t / 0.3 : 1;
        float a = (float) Math.min(1, banner / 0.6);
        int w = (int) (520 * s), h = (int) (120 * s), x = Const.UI_W / 2 - w / 2, y = 330 - h / 2;
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
        Ui.panel(g, x, y, w, h);
        if (s >= 1) {
            Ui.inkCentered(g, "LÊN CẤP!", Const.UI_W / 2, 318, 44, Ui.RED);
            Ui.inkCentered(g, "Bạn đã đạt cấp " + bannerLevel, Const.UI_W / 2, 362, 26, Ui.TEXT);
        }
        g.setComposite(old);
    }

    public void renderHelp(Graphics2D g) { renderHelp(g, Const.UI_H / 2); }

    public void renderHelp(Graphics2D g, int centerY) {
        int w = 900, h = 490, x = Const.UI_W / 2 - w / 2, y = centerY - h / 2;
        Ui.panel(g, x, y, w, h);
        Ui.inkCentered(g, "HƯỚNG DẪN", Const.UI_W / 2, y + 56, 36, Ui.RED);
        String[][] rows = {
                {"W A S D / Mũi tên", "Di chuyển (giữ Shift để chạy)"},
                {"Space", "Dùng công cụ lên ô phía trước"},
                {"E", "Nói chuyện / cửa hàng / cho vật nuôi ăn / ngủ"},
                {"1 2 3 4 / lăn chuột", "Cuốc - Bình tưới - Hạt giống - Thu hoạch"},
                {"Tab / Q / I", "Đổi hạt giống nhanh / mở túi đồ"},
                {"F", "Ăn nông sản để hồi thể lực"},
                {"F5", "Lưu game (tự lưu mỗi sáng và khi thoát)"},
                {"H / J", "Bảng / menu nhiệm vụ"}
        };
        int ry = y + 106;
        for (String[] r : rows) {
            Ui.ink(g, r[0], x + 40, ry, 22, Ui.BORDER_D);
            Ui.ink(g, r[1], x + 300, ry, 22, Ui.TEXT);
            ry += 34;
        }
        Ui.ink(g, "Cách chơi: cuốc đất > gieo hạt > tưới nước mỗi ngày > thu hoạch > bán.", x + 40, ry + 14, 20, Ui.TEXT);
        Ui.ink(g, "Dùng vàng mở khoá ruộng mới, vườn cây, chuồng gà - cừu - bò ở cửa hàng.", x + 40, ry + 46, 20, Ui.TEXT);
        Ui.ink(g, "Dân làng có dấu \"!\" trên đầu sẽ giao nhiệm vụ cho bạn.", x + 40, ry + 78, 20, Ui.TEXT);
    }

    private final int toolGap = 88;
    private final int toolR = 34;
    private final int toolY = Const.UI_H - 62;
    private final int toolHit = toolR + 4;

    private int bagX() {
        int n = Tool.values().length;
        return Const.UI_W / 2 - toolGap * (n - 1) / 2 + n * toolGap + 20;
    }

    private boolean bagHover;

    public boolean bagAt(int x, int y) {
        return Math.abs(x - bagX()) <= toolHit && Math.abs(y - toolY) <= toolHit;
    }

    public void hoverBag(boolean on) { bagHover = on; }

    public int toolSlotAt(int x, int y) {
        int n = Tool.values().length;
        int x0 = Const.UI_W / 2 - toolGap * (n - 1) / 2;
        for (int i = 0; i < n; i++) {
            if (Math.abs(x - (x0 + i * toolGap)) <= toolHit
                    && Math.abs(y - toolY) <= toolHit) return i;
        }
        return -1;
    }

    private final int promptH = 44;
    private final int promptHit = 4;
    private boolean promptShown;
    private int promptX, promptY, promptWd;

    public boolean isClickOnNpcPrompt(int x, int y) {
        if (!promptShown) return false;
        return x >= promptX - promptHit && x <= promptX + promptWd + promptHit
                && y >= promptY - promptHit && y <= promptY + promptH + promptHit;
    }
}