package farm.item;

// Loại cây trồng
public enum CropType {
    WHEAT("Lúa mì", Product.WHEAT, 2, 8, 5, 1, false, 0, 0xE8C23A),
    CARROT("Cà rốt", Product.CARROT, 3, 15, 8, 2, false, 0, 0xEE7A1E),
    TOMATO("Cà chua", Product.TOMATO, 4, 25, 12, 3, false, 0, 0xD8342A),
    PUMPKIN("Bí ngô", Product.PUMPKIN, 6, 40, 20, 5, false, 0, 0xE0801C),
    APPLE("Táo", Product.APPLE, 5, 150, 15, 3, true, 2, 0xD8342A),
    ORANGE("Cam", Product.ORANGE, 6, 250, 20, 6, true, 2, 0xF28A1E);

    public final String label;
    public final Product product;
    public final int growDays, seedPrice, xp, reqLevel, regrowDays, color;
    public final boolean tree;

    CropType(String label, Product product, int growDays, int seedPrice, int xp, int reqLevel,
             boolean tree, int regrowDays, int color) {
        this.label = label;
        this.product = product;
        this.growDays = growDays;
        this.seedPrice = seedPrice;
        this.xp = xp;
        this.reqLevel = reqLevel;
        this.tree = tree;
        this.regrowDays = regrowDays;
        this.color = color;
    }

    public String seedName() {
        return tree ? "Cây giống " + label.toLowerCase() : "Hạt " + label.toLowerCase();
    }
}
