package farm.gfx;

// Mô tả ngoại hình
public final class Look {
    public enum Hair { SHORT, LONG, BALD, BUN }

    public final int hair, skin, shirt, pants, shoes;
    public final int shirtDark, pantsDark, skinDark;
    public Hair style = Hair.SHORT;
    public int accent = 0;          
    public boolean glasses, dress;

    public Look(int hair, int skin, int shirt, int pants, int shoes) {
        this.hair = hair;
        this.skin = skin;
        this.shirt = shirt;
        this.pants = pants;
        this.shoes = shoes;
        this.shirtDark = shade(shirt, -35);
        this.pantsDark = shade(pants, -30);
        this.skinDark = shade(skin, -28);
    }

    public Look style(Hair h) { style = h; return this; }

    public Look accent(int c) { accent = c; return this; }

    public Look glasses() { glasses = true; return this; }

    public Look dress() { dress = true; return this; }

    public static int shade(int rgb, int d) {
        int r = Math.max(0, Math.min(255, ((rgb >> 16) & 255) + d));
        int g = Math.max(0, Math.min(255, ((rgb >> 8) & 255) + d));
        int b = Math.max(0, Math.min(255, (rgb & 255) + d));
        return (r << 16) | (g << 8) | b;
    }
}
