package farm.world;

import farm.item.CropType;
import farm.item.Product;

public class Plot {
    public final boolean treeSlot;
    public boolean tilled, watered;
    public CropType crop;
    public int progress;              

    public Plot(boolean treeSlot) {
        this.treeSlot = treeSlot;
        this.tilled = treeSlot;
    }

    public boolean empty() { return crop == null; }

    public boolean mature() { return crop != null && progress >= crop.growDays; }

    public int daysLeft() { return crop == null ? 0 : Math.max(0, crop.growDays - progress); }

    public int stage() {
        if (crop == null) return -1;
        if (progress >= crop.growDays) return 3;
        if (progress == 0) return 0;
        return progress * 2 >= crop.growDays ? 2 : 1;
    }

    public void plant(CropType t) {
        crop = t;
        progress = 0;
    }

    public Product harvest(boolean rain) {
        Product p = crop.product;
        if (crop.tree) {
            progress = crop.growDays - crop.regrowDays;
        } else {
            crop = null;
            progress = 0;
        }
        watered = rain;
        return p;
    }

    public int yield() { return crop != null && crop.tree ? 2 : 1; }

    public void nextDay(boolean rain) {
        if (crop != null && watered && !mature()) progress++;
        watered = rain && (tilled || treeSlot);
    }
}
