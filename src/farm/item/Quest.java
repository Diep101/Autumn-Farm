package farm.item;

public class Quest {
    public final Product product;
    public final int amount, gold, xp;

    public Quest(Product product, int amount, int gold, int xp) {
        this.product = product;
        this.amount = amount;
        this.gold = gold;
        this.xp = xp;
    }

    public String text() { return "Giao " + amount + " " + product.label; }
}
