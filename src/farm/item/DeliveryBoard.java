package farm.item;

import farm.core.Game;
import farm.audio.Sfx;
import farm.world.Zone;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class DeliveryBoard {
    public static final int UNLOCK_LEVEL = 5;
    public static final int SLOTS = 6, LOW_REP_SLOTS = 3;
    public static final int UNACCEPTED_DAYS = 2;

    public static final int REP_MAX = 100, REP_LOW = 70, REP_BAN = 50;

    private static final String[] CLIENTS = {
            "Tiệm bánh Cúc", "Quán Bồ Câu", "Chợ Đầu Làng", "Nhà hàng Hoa Mai", "Tạp hoá bà Sáu", "Xưởng mứt Cam",
            "Lữ quán Sồi", "Bếp ăn trường làng", "Nhà bà Tư", "Chợ phiên Thu", "Quán cà phê Lá", "Tiệm phở Hai Lúa"};
    private static final double[] BASE_VALUE = {210, 420, 720};
    private static final double[] BONUS = {1.9, 2.2, 2.6};

    private final Random rnd = new Random();
    private final DeliveryOrder[] slots = new DeliveryOrder[SLOTS];
    private final int[] wait = new int[SLOTS];
    private int rep = REP_MAX;
    private int banDays;

    public boolean unlocked(Game g) { return g.level.level() >= UNLOCK_LEVEL; }
    public DeliveryOrder slot(int i) { return slots[i]; }
    public int waitDays(int i) { return wait[i]; }
    public int reputation() { return rep; }
    public int banDays() { return banDays; }
    public boolean banned() { return banDays > 0; }
    public int capacity() { return rep < REP_LOW ? LOW_REP_SLOTS : SLOTS; }

    public List<DeliveryOrder> accepted() {
        List<DeliveryOrder> l = new ArrayList<>();
        for (DeliveryOrder o : slots) if (o != null && o.accepted) l.add(o);
        return l;
    }

    public int indexOf(DeliveryOrder o) {
        for (int i = 0; i < SLOTS; i++) if (slots[i] == o) return i;
        return -1;
    }

    public boolean canDeliver(Game g, DeliveryOrder o) {
        for (DeliveryOrder.Line l : o.lines) if (g.inv.count(l.product) < l.amount) return false;
        return true;
    }

    public void ensure(Game g) {
        if (!unlocked(g)) return;
        for (int i = 0; i < capacity(); i++) if (slots[i] == null && wait[i] <= 0) slots[i] = make(g);
    }

    private DeliveryOrder make(Game g) {
        int lv = g.level.level();
        int r = rnd.nextInt(10) + lv / 3 - 1;
        int tier = r < 5 ? 1 : r < 9 ? 2 : 3;
        int k = tier == 1 ? 1 + rnd.nextInt(2) : tier == 2 ? 2 : 2 + rnd.nextInt(2);

        List<Product> pool = candidates(g);
        double target = BASE_VALUE[tier - 1] * (1 + 0.05 * (lv - 1)) * (0.85 + rnd.nextDouble() * 0.3);
        List<DeliveryOrder.Line> lines = new ArrayList<>();
        double value = 0;
        int total = 0;
        for (int i = 0; i < k && !pool.isEmpty(); i++) {
            Product p = pool.remove(rnd.nextInt(pool.size()));
            int amount = (int) Math.round(target / k / p.price);
            amount = Math.max(p.price >= 100 ? 1 : 2, Math.min(30, amount));
            lines.add(new DeliveryOrder.Line(p, amount));
            value += p.price * amount;
            total += amount;
        }
        int gold = (int) Math.round(value * BONUS[tier - 1] / 5.0) * 5;
        int xp = 10 + total * 2 + tier * 12;
        boolean special = false;
        for (DeliveryOrder.Line l : lines) special |= l.product.isFish() || l.product == Product.WOOL || l.product == Product.MILK;
        int days = tier == 3 || lines.size() >= 3 || special ? 7 + rnd.nextInt(4)
                : tier == 1 ? 2 + rnd.nextInt(2) : 3 + rnd.nextInt(3);
        return new DeliveryOrder(CLIENTS[rnd.nextInt(CLIENTS.length)], lines, gold, xp, tier, days, days, false);
    }

    private List<Product> candidates(Game g) {
        List<Product> pool = new ArrayList<>();
        for (CropType c : CropType.values()) {
            if (c.reqLevel > g.level.level() + 1) continue;
            if (c.tree && !g.world.zone(Zone.Id.ORCHARD).unlocked) continue;
            pool.add(c.product);
        }
        if (g.world.zone(Zone.Id.COOP).unlocked) {
            pool.add(Product.EGG);
            pool.add(Product.MILK);
            pool.add(Product.WOOL);
        }
        if (g.inv.rod() > 0) for (Product p : Product.values()) if (p.isFish()) pool.add(p);
        return pool;
    }

    public boolean accept(int i) {
        DeliveryOrder o = slots[i];
        if (o == null || o.accepted || banned()) return false;
        o.accepted = true;
        o.daysLeft = o.days;
        return true;
    }

    public void decline(int i) {
        if (slots[i] == null || slots[i].accepted) return;
        free(i);
    }

    private void free(int i) {
        slots[i] = null;
        wait[i] = 1;
    }

    public void begin(Game g, DeliveryOrder o) {
        for (DeliveryOrder.Line l : o.lines) g.inv.remove(l.product, l.amount);
        int i = indexOf(o);
        if (i >= 0) free(i);
    }

    public void pay(Game g, DeliveryOrder o){
        g.inv.addGold(o.gold);
        Sfx.coin();
        g.particles.text(g.player.x, g.player.y - 34, "+" + o.gold + "g", 0xF2B824);
        g.gainXp(o.xp);
        rep = Math.min(REP_MAX, rep + o.repGain());
        g.hud.toast("Đã giao đơn của " + o.client + "! Uy tín +" + o.repGain() + "%");
    }

    public void newDay(Game g) {
        for (int i = 0; i < SLOTS; i++) if (slots[i] == null && wait[i] > 0) wait[i]--;
        if (banDays > 0) banDays--;
        else rep = Math.min(REP_MAX, rep + 5);
        for (int i = 0; i < SLOTS; i++) {
            DeliveryOrder o = slots[i];
            if (o != null && !o.accepted && ++o.age >= UNACCEPTED_DAYS) {
                slots[i] = null;
                wait[i] = 0;
                continue;
            }
            if (o == null || !o.accepted || --o.daysLeft > 0) continue;
            free(i);
            fail(g, o);
        }
        ensure(g);
    }

    private void fail(Game g, DeliveryOrder o) {
        rep = Math.max(0, rep - o.penalty());
        g.hud.toast("Đơn của " + o.client + " quá hạn! Uy tín -" + o.penalty() + "%");
        if (rep < REP_BAN && banDays == 0) {
            banDays = rep >= 40 ? 1 : rep >= 25 ? 2 : 3;
            g.hud.toast("Uy tín quá thấp! Bị cấm nhận đơn " + banDays + " ngày.");
        }
    }

    public void saveTo(java.util.Properties p) {
        p.setProperty("board.rep", String.valueOf(rep));
        p.setProperty("board.ban", String.valueOf(banDays));
        for (int i = 0; i < SLOTS; i++) {
            p.setProperty("board.wait." + i, String.valueOf(wait[i]));
            if (slots[i] != null) p.setProperty("board.slot." + i, slots[i].encode());
        }
    }

    public void loadFrom(java.util.Properties p) {
        rep = Integer.parseInt(p.getProperty("board.rep", String.valueOf(REP_MAX)));
        banDays = Integer.parseInt(p.getProperty("board.ban", "0"));
        for (int i = 0; i < SLOTS; i++) {
            wait[i] = Integer.parseInt(p.getProperty("board.wait." + i, "0"));
            String s = p.getProperty("board.slot." + i);
            slots[i] = s == null ? null : DeliveryOrder.decode(s);
        }
    }
}
