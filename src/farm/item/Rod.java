package farm.item;

import java.util.Random;

// Cần câu.
public enum Rod {
    BAMBOO("Cần câu tre", 700, 4, 2.0, 5.0, 0.9, 0.16, new int[]{50, 30, 16, 4, 0}),
    IRON("Cần câu sắt", 1200, 5, 1.5, 4.0, 1.2, 0.20, new int[]{30, 32, 24, 12, 2}),
    GOLD("Cần câu vàng", 2200, 7, 1.0, 3.0, 1.5, 0.24, new int[]{15, 25, 28, 24, 8});

    private static final Product[] FISH = {Product.FISH_CRUCIAN, Product.FISH_PERCH, Product.FISH_CARP,
            Product.FISH_SALMON, Product.FISH_KOI};
            
    private static final int[] XP = {2, 3, 5, 9, 25};

    public final String label;
    public final int price, reqLevel;
    public final double waitMin, waitMax, window, zone;
    private final int[] weights;

    Rod(String label, int price, int reqLevel, double waitMin, double waitMax, double window, double zone, int[] weights) {
        this.label = label;
        this.price = price;
        this.reqLevel = reqLevel;
        this.waitMin = waitMin;
        this.waitMax = waitMax;
        this.window = window;
        this.zone = zone;
        this.weights = weights;
    }

    public int level() { return ordinal() + 1; }

    public static Rod of(int level) {
        if (level <= 0) return null;
        return values()[Math.min(level, values().length) - 1];
    }

    public static Rod next(int level) {
        return level >= values().length ? null : values()[Math.max(0, level)];
    }

    private static final int SWEET_BOOST = 3;

    private int weight(int i, boolean sweet) {
        return sweet && i >= 3 ? Math.max(weights[i], 1) * SWEET_BOOST : weights[i];
    }

    public Product roll(Random r, boolean sweet) {
        int total = 0;
        for (int i = 0; i < weights.length; i++) total += weight(i, sweet);
        int k = r.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            k -= weight(i, sweet);
            if (k < 0) return FISH[i];
        }
        return FISH[0];
    }

    public double missChance(double pos) {
        double d = Math.abs(pos - 0.5), half = zone / 2;
        if (d <= half) return 0;
        return 0.15 + 0.70 * Math.min(1, (d - half) / (0.5 - half));
    }

    public static int xpFor(Product fish) {
        for (int i = 0; i < FISH.length; i++) if (FISH[i] == fish) return XP[i];
        return 0;
    }

    public int rarePercent(boolean sweet) {
        int total = 0, rare = 0;
        for (int i = 0; i < weights.length; i++) {
            total += weight(i, sweet);
            if (i >= 3) rare += weight(i, sweet);
        }
        return Math.round(rare * 100f / total);
    }

    public String describe() {
        return "Chờ " + fmt(waitMin) + "-" + fmt(waitMax) + "s. Vùng xanh " + Math.round(zone * 100) + "%: cá hồi/koi "
                + rarePercent(true) + "% (ngoài vùng " + rarePercent(false) + "%, dễ trượt). Vạch chạy " + fmt(window) + "s.";
    }

    private static String fmt(double d) { return String.format("%.1f", d).replace(',', '.'); }
}
