package farm.item;

import java.util.EnumMap;
import java.util.Map;

// túi đồ
public class Inventory {
    private int gold;
    private int feed;
    public static final int MAX_CASTS = 3;  
    private int rod, bait, casts = MAX_CASTS;  
    private final Map<Product, Integer> products = new EnumMap<>(Product.class);
    private final Map<CropType, Integer> seeds = new EnumMap<>(CropType.class);

    public int gold() { return gold; }

    // hàm tạo mới
    public void clear() {
        gold = 0;
        feed = 0;
        rod = 0;
        bait = 0;
        casts = MAX_CASTS;
        products.clear();
        seeds.clear();
    }

    public void setGold(int n) { gold = Math.max(0, n); }

    public void setFeed(int n) { feed = Math.max(0, n); }

    public void setCount(Product p, int n) { products.put(p, Math.max(0, n)); }

    public void setSeeds(CropType t, int n) { seeds.put(t, Math.max(0, n)); }

    public void addGold(int n) { gold += n; }

    public boolean spendGold(int n) {
        if (gold < n) return false;
        gold -= n;
        return true;
    }

    public int rod() { return rod; }

    public void setRod(int level) { rod = Math.max(0, Math.min(3, level)); }

    public int bait() { return bait; }

    public void setBait(int n) { bait = Math.max(0, n); }

    public void addBait(int n) { bait += n; }

    public boolean useBait() {
        if (bait <= 0) return false;
        bait--;
        return true;
    }

    public int casts() { return casts; }

    public void setCasts(int n) { casts = Math.max(0, Math.min(MAX_CASTS, n)); }

    public boolean useCast() {
        if (casts <= 0) return false;
        casts--;
        return true;
    }

    public void refundCast() { casts = Math.min(MAX_CASTS, casts + 1); }

    public void resetCasts() { casts = MAX_CASTS; }

    public int feed() { return feed; }

    public void addFeed(int n) { feed += n; }

    public boolean useFeed() {
        if (feed <= 0) return false;
        feed--;
        return true;
    }

    public int count(Product p) { return products.getOrDefault(p, 0); }

    public void add(Product p, int n) { products.merge(p, n, Integer::sum); }

    public boolean remove(Product p, int n) {
        if (count(p) < n) return false;
        products.put(p, count(p) - n);
        return true;
    }

    public int seeds(CropType t) { return seeds.getOrDefault(t, 0); }

    public void addSeeds(CropType t, int n) { seeds.merge(t, n, Integer::sum); }

    public boolean useSeed(CropType t) {
        if (seeds(t) <= 0) return false;
        seeds.put(t, seeds(t) - 1);
        return true;
    }
}
