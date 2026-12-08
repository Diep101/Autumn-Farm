package farm.item;

// vật phẩm
public enum Product {
    WHEAT("Lúa mì", 18), CARROT("Cà rốt", 34), TOMATO("Cà chua", 60), PUMPKIN("Bí ngô", 130),
    APPLE("Táo", 40), ORANGE("Cam", 55),
    EGG("Trứng", 15), MILK("Sữa", 45), WOOL("Len", 32),
    FISH_CRUCIAN("Cá diếc", 22), FISH_PERCH("Cá rô", 36), FISH_CARP("Cá chép", 62),
    FISH_SALMON("Cá hồi", 105), FISH_KOI("Cá koi vàng", 260);

    public final String label;
    public final int price;

    public boolean isFish() { return name().startsWith("FISH_"); }

    Product(String label, int price) {
        this.label = label;
        this.price = price;
    }
}
