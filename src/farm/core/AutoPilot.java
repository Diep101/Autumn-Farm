package farm.core;

import farm.entity.Player;
import farm.world.World;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

//điều khiển và tương tác nhân vật bằng chuột
public class AutoPilot {
    private static final int TILE = Const.TILE;
    private static final double SPEED = 88;
    private static final double STUCK_LIMIT = 0.8;
    private static final int CURSOR_ALPHA = 150;

    private int hoverX = -1, hoverY = -1;
    private boolean mouseSelect;

    private int goalX = -1, goalY = -1;
    private Interactable goalTarget;
    private int retries;
    private final List<int[]> path = new ArrayList<>();
    private int step;
    private double stuck;

    public boolean autoWalking() {
        return goalX >= 0;
    }

    public void update(Game g, double dt) {
        // bấm phím di chuyển -> trả quyền điều khiển về bàn phím
        if (g.input.anyDown(KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN,
                KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S)) {
            cancel();
            mouseSelect = false;
            return;
        }
        if (g.input.mouseMoved()) {
            Point ui = g.toUi(g.input.mouseX(), g.input.mouseY());
            if (ui == null) {
                hoverX = hoverY = -1;
                mouseSelect = false; // chuột ra ngoài vùng game
            } else {
                Point t = tileAt(g, ui);
                hoverX = t.x;
                hoverY = t.y;
                mouseSelect = true;
            }
        }
        if (goalX >= 0)
            walkToGoal(g, dt);
    }

    public void click(Game g, Point ui) {
        if (ui == null)
            return;

        Point world = worldPixelAt(g, ui);
        Interactable target = hitInteractable(g, world.x, world.y);
        Point t = target != null ? tileOf(target) : tileAt(g, ui);

        hoverX = t.x;
        hoverY = t.y;
        mouseSelect = true;

        Player p = g.player;
        cancel(); // bỏ chuyến đi cũ
        if (!buildPath(g.world, p.tileX(), p.tileY(), t.x, t.y)) {
            g.hud.toast(target != null ? "Không tìm được đường tới đó." : "Không tìm được đường tới ô này");
            return;
        }
        goalX = t.x;
        goalY = t.y;
        goalTarget = target;
        retries = 0;
    }

    // Tìm vật thể có vùng tương tác (wx, wy).
    private static Interactable hitInteractable(Game g, int wx, int wy) {
        Interactable best = null;
        double bestD = Double.MAX_VALUE;
        List<Interactable> all = new ArrayList<>(g.world.npcs);
        all.addAll(g.world.animals);
        all.addAll(g.world.fixed);
        for (Interactable it : all) {
            Rectangle2D b = it.interactBounds();
            if (!b.contains(wx, wy))
                continue;
            if (it.prompt(g) == null)
                continue;
            double dx = wx - b.getCenterX(), dy = wy - b.getCenterY();
            double d = dx * dx + dy * dy;
            if (d < bestD) {
                bestD = d;
                best = it;
            }
        }
        return best;

    }

    // ô tâm vùng tương tác
    private static Point tileOf(Interactable target) {
        Rectangle2D b = target.interactBounds();
        return new Point((int) Math.floor(b.getCenterX() / TILE), (int) Math.floor(b.getCenterY() / TILE));

    }

    private void cancel() {
        goalX = goalY = -1;
        goalTarget = null;
        path.clear();
        step = 0;
        stuck = 0;
    }

    private void walkToGoal(Game g, double dt) {
        Player p = g.player;
        if (p.busy())
            return;
        if (step >= path.size()) {
            act(g);
            return;
        }

        int[] wp = path.get(step);
        double tx = wp[0] * TILE + TILE / 2.0;
        double ty = wp[1] * TILE + TILE - 2;
        double dx = tx - p.x, dy = ty - p.y;
        double dist = Math.sqrt(dx * dx + dy * dy);
        double len = SPEED * dt;

        if (dist <= len || dist < 0.6) {
            p.x = tx;
            p.y = ty;
            p.moving = true;
            step++;
            stuck = 0;
            return;
        }

        p.facing = Math.abs(dx) > Math.abs(dy) // nhìn theo hướng
                ? (dx > 0 ? Direction.RIGHT : Direction.LEFT)
                : (dy > 0 ? Direction.DOWN : Direction.UP);

        if (p.walk(g.world, dx / dist * len, dy / dist * len, dt)) {
            stuck = 0;
        } else if ((stuck += dt) > STUCK_LIMIT) {
            cancel();
            g.hud.toast("Bị chặn đường, không tới được ô này.");
        }
    }

    // tương tác với vật thể đích
    private void act(Game g) {
        Player p = g.player;
        int dx = goalX - p.tileX(), dy = goalY - p.tileY();
        int gx = goalX, gy = goalY;
        Interactable target = goalTarget;
        int tries = retries;
        cancel();
        if (target != null) {
            interactWith(g, target, tries);
            return;
        }
        if (Math.max(Math.abs(dx), Math.abs(dy)) > 1) {
            return;
        }
        if (dx != 0 || dy != 0) {
            p.facing = dy != 0 ? (dy > 0 ? Direction.DOWN : Direction.UP)
                    : (dx > 0 ? Direction.RIGHT : Direction.LEFT);
        }
        if (g.world.plotAt(gx, gy) != null)
            Actions.useTool(g, gx, gy);
    }

    private void interactWith(Game g, Interactable target, int tries) {
        Player p = g.player;
        Rectangle2D b = target.interactBounds();
        double dx = b.getCenterX() - p.x, dy = b.getCenterY() - p.y;
        p.facing = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? Direction.RIGHT : Direction.LEFT)
                : (dy > 0 ? Direction.DOWN : Direction.UP);
        if (b.intersects(p.interactRect()) && target.prompt(g) != null) {
            target.interact(g);
            return;
        }
        Point t = tileOf(target);
        if (tries < 3 && buildPath(g.world, p.tileX(), p.tileY(), t.x, t.y)) {
            goalX = t.x;
            goalY = t.y;
            goalTarget = target;
            retries = tries + 1;
        } else {
            g.hud.toast("Không tới gần được.");
        }
    }

    private boolean buildPath(World w, int sx, int sy, int gx, int gy) {
        path.clear();
        if (sx == gx && sy == gy)
            return true;
        int n = World.W * World.H;
        int[] prev = new int[n];
        int[] queue = new int[n];
        boolean[] seen = new boolean[n];
        int start = sy * World.W + sx;
        int head = 0, tail = 0;
        int best = -1;
        seen[start] = true;
        prev[start] = -1;
        queue[tail++] = start;
        final int[] DX = { 0, 1, 0, -1 }, DY = { -1, 0, 1, 0 };
        while (head < tail) {
            int cur = queue[head++];
            int cx = cur % World.W, cy = cur / World.W;
            if (Math.abs(cx - gx) <= 1 && Math.abs(cy - gy) <= 1
                    && (cx != gx || cy != gy)) {
                best = cur;
                break;
            }
            for (int i = 0; i < 4; i++) {
                int nx = cx + DX[i], ny = cy + DY[i];
                if (nx < 0 || ny < 0 || nx >= World.W || ny >= World.H)
                    continue;
                if (w.solid(nx, ny))
                    continue;
                int ni = ny * World.W + nx;
                if (seen[ni])
                    continue;
                seen[ni] = true;
                prev[ni] = cur;
                queue[tail++] = ni;
            }
        }
        if (best < 0)
            return false;
        for (int c = best; c != start && c >= 0; c = prev[c]) {
            path.add(new int[] { c % World.W, c / World.W });
        }
        Collections.reverse(path);
        return true;
    }

    public void render(Graphics2D g, Game game) {
        if (game.state != Game.State.PLAY)
            return;
        if (goalX >= 0) {
            renderCursor(g, goalX, goalY);
            return;
        }
        if (mouseSelect && hoverX >= 0) {
            renderCursor(g, hoverX, hoverY);
            return;
        }
        if (game.player.busy())
            return;
        int tx = game.player.targetX(), ty = game.player.targetY();
        if (game.world.plotAt(tx, ty) == null)
            return;
        renderCursor(g, tx, ty);
    }

    // viền ô
    private static void renderCursor(Graphics2D g, int x, int y) {
        g.setColor(new Color(255, 255, 255, CURSOR_ALPHA));
        g.drawRect(x * TILE, y * TILE, TILE - 1, TILE - 1);
        g.setColor(new Color(255, 255, 255, CURSOR_ALPHA / 3));
        g.drawRect(x * TILE + 1, y * TILE + 1, TILE - 3, TILE - 3);
    }

    private static Point worldPixelAt(Game g, Point ui) {
        int wx = (int) Math.floor(ui.x / (double) Const.UI_SCALE) + g.camera.ix();
        int wy = (int) Math.floor(ui.y / (double) Const.UI_SCALE) + g.camera.iy();
        return new Point(wx, wy);
    }

    private static Point tileAt(Game g, Point ui) {
        Point w = worldPixelAt(g, ui);
        return new Point(Math.floorDiv(w.x, TILE), Math.floorDiv(w.y, TILE));
    }
}
