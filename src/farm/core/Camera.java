package farm.core;

public class Camera {
    public double x, y;

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public void snapTo(double tx, double ty) {
        x = clamp(tx - Const.VIEW_W / 2.0, 0, Const.MAP_W * Const.TILE - Const.VIEW_W);
        y = clamp(ty - Const.VIEW_H / 2.0, 0, Const.MAP_H * Const.TILE - Const.VIEW_H);
    }

    public void follow(double tx, double ty, double dt) {
        snapTo(Math.round(tx), Math.round(ty));
    }

    public int ix() {
        return (int) Math.round(x);
    }

    public int iy() {
        return (int) Math.round(y);
    }
}
