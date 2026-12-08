package farm.item;

import java.util.ArrayList;
import java.util.List;

public class DeliveryOrder {
    public static final class Line {
        public final Product product;
        public final int amount;

        public Line(Product product, int amount) {
            this.product = product;
            this.amount = amount;
        }
    }

    public final String client;
    public final List<Line> lines;
    public final int gold, xp;
    public final int tier;
    public final int days;
    public int daysLeft;
    public boolean accepted;
    public int age;

    public DeliveryOrder(String client, List<Line> lines, int gold, int xp, int tier, int days, int daysLeft, boolean accepted) {
        this.client = client;
        this.lines = lines;
        this.gold = gold;
        this.xp = xp;
        this.tier = tier;
        this.days = days;
        this.daysLeft = daysLeft;
        this.accepted = accepted;
    }

    public int totalAmount() {
        int n = 0;
        for (Line l : lines) n += l.amount;
        return n;
    }

    public int penalty() { return 6 + 4 * tier; }

    public int repGain() { return 6 + 2 * tier; }

    public String text() {
        StringBuilder sb = new StringBuilder();
        for (Line l : lines) sb.append(sb.length() == 0 ? "" : ", ").append(l.amount).append(' ').append(l.product.label);
        return sb.toString();
    }

    public String deadlineText() {
        if (!accepted) return "Hạn " + days + " ngày";
        return daysLeft <= 1 ? "Hạn chót hôm nay!" : "Còn " + daysLeft + " ngày";
    }

    public boolean urgent() { return accepted && daysLeft <= 1; }

    public String encode() {
        StringBuilder sb = new StringBuilder();
        for (Line l : lines) sb.append(sb.length() == 0 ? "" : ";").append(l.product.name()).append(':').append(l.amount);
        return client + "|" + gold + "|" + xp + "|" + tier + "|" + days + "|" + daysLeft + "|" + (accepted ? 1 : 0) + "|" + sb + "|" + age;
    }

    public static DeliveryOrder decode(String s) {
        String[] v = s.split("\\|");
        List<Line> lines = new ArrayList<>();
        for (String part : v[7].split(";")) {
            String[] pa = part.split(":");
            lines.add(new Line(Product.valueOf(pa[0]), Integer.parseInt(pa[1])));
        }
        DeliveryOrder o = new DeliveryOrder(v[0], lines, Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]),
                Integer.parseInt(v[4]), Integer.parseInt(v[5]), "1".equals(v[6]));
        if (v.length > 8) o.age = Integer.parseInt(v[8]);
        return o;
    }
}
