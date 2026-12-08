package farm.entity;

import farm.core.Game;
import farm.gfx.Look;
import farm.world.Zone;

import java.awt.geom.Rectangle2D;

public class Shopkeeper extends Npc {
    private final Rectangle2D counter;

    public Shopkeeper(double x, double y, Rectangle2D counter) {
        super("Lyra", new Look(0x30B0A0, 0xF0C090, 0x3A9A6A, 0x3A6A4A, 0x3A2A1E)
                .style(Look.Hair.LONG).glasses().dress(), x, y, 0, "Hoan nghênh quý khách!");
        this.counter = counter;
    }

    @Override
    public Rectangle2D interactBounds() { return counter; }

    @Override
    public String prompt(Game game) { return "Vào cửa hàng của Lyra"; }

    @Override
    public void interact(Game game) { game.openShop(); }

    @Override
    public boolean wantsBubble(Game g) {
        for (Zone z : g.world.zones)
            if (!z.unlocked && g.level.level() >= z.reqLevel && g.inv.gold() >= z.price) return true;
        return false;
    }
}
