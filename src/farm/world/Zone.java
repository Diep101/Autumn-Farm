package farm.world;

import java.awt.geom.Rectangle2D;
 
public class Zone {
    public enum Kind { FIELD, ORCHARD, PEN }

    public enum Id { FIELD1, FIELD2, ORCHARD, COOP, SHEEP, BARN }

    public final Id id;
    public final String name, desc;
    public final Kind kind;
    public final int ix, iy, iw, ih;      
    public final int price, reqLevel;
    public boolean unlocked;

    public Zone(Id id, String name, String desc, Kind kind, int ix, int iy, int iw, int ih, int price, int reqLevel) {
        this.id = id;
        this.name = name;
        this.desc = desc;
        this.kind = kind;
        this.ix = ix;
        this.iy = iy;
        this.iw = iw;
        this.ih = ih;
        this.price = price;
        this.reqLevel = reqLevel;
        this.unlocked = price == 0;
    }
 
    public int gateX() { return ix + iw / 2 - 1; }

    public int gateY() { return iy - 1; }

    public boolean inside(int tx, int ty) {
        return tx >= ix && tx < ix + iw && ty >= iy && ty < iy + ih;
    }

    public boolean onRing(int tx, int ty) {
        return tx >= ix - 1 && tx <= ix + iw && ty >= iy - 1 && ty <= iy + ih && !inside(tx, ty);
    }

    public boolean isGate(int tx, int ty) {
        return ty == gateY() && (tx == gateX() || tx == gateX() + 1);
    }
 
    public Rectangle2D.Double pixels() {
        return new Rectangle2D.Double(ix * 16.0, iy * 16.0, iw * 16.0, ih * 16.0);
    }

    public int animalCap() {
        switch (id) {
            case COOP: return 6;
            case SHEEP: return 5;
            case BARN: return 4;
            default: return 0;
        }
    }
}
