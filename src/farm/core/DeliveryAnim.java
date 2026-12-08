package farm.core;

import farm.gfx.DeliverySprites;
import farm.item.DeliveryOrder;

import java.awt.*;
import java.awt.image.BufferedImage;

// Hoạt ảnh giao hàng.
public final class DeliveryAnim {
    private enum Phase { IN, LOAD, OUT }

    public static final double STOP_X = 34.5 * 16;
    private static final double ROAD_Y = 12 * 16 + 8;
    private static final double IN_T = 1.4, LOAD_T = 1.6, OUT_T = 1.3;
    private static final double CRATE_GAP = 0.4, CRATE_T = 0.45;
    private static final int CRATES = 3;

    private Phase phase = Phase.IN;
    private DeliveryOrder order;
    private double t, startX, endX, truckX, wheelPhase;
    private boolean paid;

    public void start(Game g, DeliveryOrder o) {
        order = o;
        phase = Phase.IN;
        t = 0;
        paid = false;
        wheelPhase = 0;
        startX = g.camera.ix() - DeliverySprites.TRUCK_W;
        endX = g.camera.ix() + Const.VIEW_W + DeliverySprites.TRUCK_W;
        truckX = startX;
        g.player.moving = false;
        g.state = Game.State.DELIVERY;
    }

    public void update(Game g, double dt) {
        if (g.input.confirm() || g.input.cancel() || g.input.clicked()) {
            finish(g);
            return;
        }
        t += dt;
        double prev = truckX;
        switch (phase) {
            case IN:
                truckX = startX + (STOP_X - startX) * easeOut(Math.min(1, t / IN_T));
                if (t >= IN_T) next(Phase.LOAD);
                break;
            case LOAD:
                truckX = STOP_X;
                if (!paid && t >= (CRATES - 1) * CRATE_GAP + CRATE_T) {
                    paid = true;
                    g.board.pay(g, order);
                }
                if (t >= LOAD_T) next(Phase.OUT);
                break;
            default:
                double k = Math.min(1, t / OUT_T);
                truckX = STOP_X + (endX - STOP_X) * k * k;
                if (t >= OUT_T) finish(g);
                break;
        }
        wheelPhase += Math.abs(truckX - prev);
    }

    private void next(Phase p) {
        phase = p;
        t = 0;
    }

    private void finish(Game g) {
        if (!paid) {
            paid = true;
            g.board.pay(g, order);
        }
        g.state = Game.State.PLAY;
    }

    private static double easeOut(double k) { return 1 - Math.pow(1 - k, 3); }

    public void renderWorld(Graphics2D g, Game game, double time) {
        if (game.state != Game.State.DELIVERY) return;
        BufferedImage truck = DeliverySprites.truck();
        int tx = (int) Math.round(truckX) - truck.getWidth() / 2;
        double moving = phase == Phase.LOAD ? 0 : 1;
        int bob = moving > 0 && ((int) (time * 14) % 2 == 0) ? 1 : 0;
        int ty = (int) ROAD_Y - truck.getHeight() - bob;

        g.setColor(new Color(0, 0, 0, 60));
        g.fillOval(tx + 2, (int) ROAD_Y - 4, truck.getWidth() - 4, 7);
        g.drawImage(truck, tx, ty, null);
        int frame = (int) (wheelPhase / 3.0);
        g.drawImage(DeliverySprites.wheel(frame), tx + 10 - 4, ty + 25 - 4, null);
        g.drawImage(DeliverySprites.wheel(frame), tx + 46 - 4, ty + 25 - 4, null);

        // Thùng hàng di chuyển lên xe.
        BufferedImage crate = DeliverySprites.crate();
        double sx0 = STOP_X - 14, sy0 = 9 * 16 - 8;
        for (int i = 0; i < CRATES; i++) {
            double k;
            if (phase == Phase.IN) k = 0;
            else if (phase == Phase.LOAD) k = clamp((t - i * CRATE_GAP) / CRATE_T);
            else k = 1;
            double bedX = truckX - 20 + i * 11, bedY = ty + 9;
            double cx, cy;
            if (k <= 0) {
                cx = sx0 + i * 12;
                cy = sy0;
            } else {
                double sx = sx0 + i * 12;
                cx = sx + (bedX - sx) * k;
                cy = sy0 + (bedY - sy0) * k - Math.sin(k * Math.PI) * 16;
            }
            g.drawImage(crate, (int) Math.round(cx) - 6, (int) Math.round(cy) - 6, null);
        }
    }

    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
}
