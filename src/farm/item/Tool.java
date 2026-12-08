package farm.item;

public enum Tool {
    HOE("Cuốc"), WATER("Bình tưới"), SEED("Hạt giống"), HAND("Thu hoạch");

    public final String label;

    Tool(String label) { this.label = label; }
}
