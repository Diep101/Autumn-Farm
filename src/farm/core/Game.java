package farm.core;

import farm.audio.Bgm;
import farm.audio.Sfx;
import farm.audio.SoundService;
import farm.entity.Animal;
import farm.entity.Npc;
import farm.gfx.Drawable;
import farm.gfx.Light;
import farm.gfx.Particles;
import farm.item.*;
import farm.ui.DeliveryUi;
import farm.ui.DialogueBox;
import farm.ui.Hud;
import farm.ui.InventoryUi;
import farm.ui.ShopUi;
import farm.ui.Ui;
import farm.world.Plot;
import farm.world.World;
import farm.world.Zone;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

// Vòng lặp chính của game.
public class Game extends JPanel {
    public enum State { TITLE, PLAY, DIALOGUE, SHOP, SLEEP, INVENTORY, FISHING, BOARD, DELIVERY}

    public final Input input = new Input();
    public final Camera camera = new Camera();
    public final DayNight clock = new DayNight();
    public final Inventory inv = new Inventory();
    public final LevelSystem level = new LevelSystem();
    public final World world = new World();
    public final farm.entity.Player player = new farm.entity.Player(8 * 16, 10 * 16 + 6);
    public final Particles particles = new Particles();
    public final Hud hud = new Hud();
    public final AutoPilot pilot = new AutoPilot();
    public final Fishing fishing = new Fishing();
    public final DeliveryBoard board = new DeliveryBoard();
    public final DeliveryAnim delivery = new DeliveryAnim();
    private final DeliveryUi deliveryUi = new DeliveryUi();
    private final ShopUi shopUi = new ShopUi();
    private final InventoryUi inventoryUi = new InventoryUi();

    public State state = State.TITLE;
    public Weather weather = Weather.SUNNY;
    public Tool tool = Tool.HOE;
    public CropType seed = CropType.WHEAT;

    private final Random rnd = new Random();
    private final BufferedImage view = new BufferedImage(Const.VIEW_W, Const.VIEW_H, BufferedImage.TYPE_INT_RGB);
    private final BufferedImage nightLayer = new BufferedImage(Const.VIEW_W, Const.VIEW_H, BufferedImage.TYPE_INT_ARGB);
    private final List<Drawable> drawList = new ArrayList<>();
    private DialogueBox dialogue;
    private Interactable nearby;
    private String nearbyText;
    private double time, sleepT;
    private boolean slept, passedOut;
    public boolean hasSave;
    private String titleMsg;
    private long last;
    private Timer timer;
    private int shopMouseX = -1, shopMouseY = -1;

    private String bgmTrack;

    // Số giây màn hình đen trước khi phát âm thanh buổi sáng.
    private static final double MORNING_BLACK = 1.0;

    private double morningAt = Double.MAX_VALUE;
    private double brightenAt = Double.MAX_VALUE;
    private boolean morningPlayed;

    public Game() {
        setPreferredSize(new Dimension(Const.UI_W, Const.UI_H));
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        addKeyListener(input);
        addMouseWheelListener(input);
        addMouseListener(input);
        addMouseMotionListener(input);
        inv.addGold(200);
        inv.addSeeds(CropType.WHEAT, 8);
        inv.addFeed(6);
        camera.snapTo(player.x, player.y - 10);
        for (Npc n : world.npcs) n.rollQuest(this);
        board.ensure(this);
        hasSave = SaveGame.exists();
        Sfx.preload();
    }

    public void start() {
        last = System.nanoTime();
        timer = new Timer(16, e -> {
            long now = System.nanoTime();
            double dt = Math.min(0.05, (now - last) / 1e9);
            last = now;
            update(dt);
            repaint();
            Toolkit.getDefaultToolkit().sync();
        });
        timer.start();
    }

    public void say(String speaker, String... lines) {
        dialogue = new DialogueBox(speaker, lines, null);
        state = State.DIALOGUE;
    }

    public void ask(String speaker, String question, Runnable onYes) {
        dialogue = new DialogueBox(speaker, new String[]{question}, onYes);
        state = State.DIALOGUE;
    }

    public void askSleep() {
        ask("Nhà của bạn", "Đi ngủ để sang ngày mới? (cây trồng sẽ lớn thêm, thể lực hồi đầy)", () -> startSleep(false));
    }

    public void openShop() { openShop(0); }

    public void openShop(int tab) {
        shopUi.open(tab);
        shopMouseX = -1;
        shopMouseY = -1;
        state = State.SHOP;
        Sfx.openUi();
    }

    public void closeShop() {
        state = State.PLAY;
        Sfx.closeUi();
    }

    public void openBoard() {
        board.ensure(this);
        deliveryUi.open();
        shopMouseX = -1;
        shopMouseY = -1;
        state = State.BOARD;
        Sfx.openUi();
    }

    public void closeBoard() {
        state = State.PLAY;
        Sfx.closeUi();
    }

    public void setTool(Tool t) {
        if (t == null || t == tool) return;
        tool = t;
        Sfx.toolSwap();
    }

    public void saveGame(boolean announce) {
        if (state == State.TITLE) return;
        try {
            SaveGame.save(this);
            if (announce) hud.toast("Đã lưu game.");
        } catch (Exception e) {
            hud.toast("Không lưu được: " + e.getMessage());
        }
    }

    private void updateTitle() {
        if (hasSave && input.pressed(KeyEvent.VK_N)) {
            SaveGame.backup();
            state = State.PLAY;
        } else if (input.confirm()) {
            if (hasSave) {
                try {
                    SaveGame.load(this);
                    state = State.PLAY;
                    hud.toast("Đã tải game - chào mừng trở lại!");
                } catch (Exception e) {
                    SaveGame.backup();
                    hasSave = false;
                    titleMsg = "Không đọc được bản lưu - nhấn E để bắt đầu ván mới.";
                }
            } else {
                state = State.PLAY;
            }
        }
    }

    public String nearbyPrompt() { return nearbyText; }

    public void gainXp(int amount) {
        particles.text(player.x, player.y - 34, "+" + amount + " XP", 0x9AE07A);
        int before = level.level();
        int gained = level.addXp(amount);
        if (gained <= 0) return;
        Sfx.levelUp();
        hud.levelUp(level.level());
        player.energy = player.maxEnergy(level.level());
        particles.sparkle(player.x, player.y - 12, 0xFFE070, 24);
        for (int lv = before + 1; lv <= level.level(); lv++) {
            List<String> unlocks = new ArrayList<>();
            for (CropType c : CropType.values()) if (c.reqLevel == lv) unlocks.add(c.label);
            for (Zone z : world.zones) if (z.reqLevel == lv && z.price > 0) unlocks.add(z.name);
            if (lv == DeliveryBoard.UNLOCK_LEVEL) unlocks.add("Bảng giao hàng");
            if (!unlocks.isEmpty()) hud.toast("Cấp " + lv + " mở: " + String.join(", ", unlocks));
        }
    }

    public void update(double dt) {
        time += dt;
        switch (state) {
            case TITLE:
                updateTitle();
                break;
            case PLAY:
                updatePlay(dt);
                break;
            case DIALOGUE:
                dialogue.update(dt, input);
                if (dialogue.finished()) {
                    state = State.PLAY;
                    if (dialogue.yes() && dialogue.onYes() != null) dialogue.onYes().run();
                }
                break;
            case BOARD:
                if(input.clicked()) {
                    Point clicked = toUi(input.mouseX(), input.mouseY());
                    if(clicked == null || !deliveryUi.click(this, clicked.x, clicked.y)) closeBoard();
                }if(state == State.BOARD) deliveryUi.update(this);
                break;
            case DELIVERY:
                delivery.update(this, dt);
                break;
            case SHOP:
                if (input.mouseX() != shopMouseX || input.mouseY() != shopMouseY) {
                    shopMouseX = input.mouseX();
                    shopMouseY = input.mouseY();
                    Point hovered = toUi(shopMouseX, shopMouseY);
                    if (hovered != null) shopUi.hover(this, hovered.x, hovered.y);
                }
                if (input.clicked()) {
                    Point clicked = toUi(input.mouseX(), input.mouseY());
                    if(clicked == null || !shopUi.click(this, clicked.x, clicked.y)) closeShop();
                }
                shopUi.update(this);    
                break;
            case SLEEP:
                updateSleep(dt);
                break;
            case INVENTORY:
                inventoryUi.update(this, dt);
                break;
            case FISHING:
                fishing.update(this, dt);
                break;
        }
        updateBgm();
        hud.update(dt);
        particles.update(dt);
        particles.updateAmbient(dt, camera.ix(), camera.iy(), weather == Weather.RAINY);
        input.endFrame();
    }

    private void updatePlay(double dt) {
        clock.update(dt);
        player.update(this, dt);
        pilot.update(this, dt);
        for (Npc n : world.npcs) n.update(this, dt);
        for (Animal a : world.animals) a.update(this, dt);
        SoundService.updateAnimals(player.x, player.y, world.animals, dt);
        camera.follow(player.x, player.y - 10, dt);
        Point ui = toUi(input.mouseX(), input.mouseY());

        if (input.pressed(KeyEvent.VK_1)) setTool(Tool.HOE);
        if (input.pressed(KeyEvent.VK_2)) setTool(Tool.WATER);
        if (input.pressed(KeyEvent.VK_3)) setTool(Tool.SEED);
        if (input.pressed(KeyEvent.VK_4)) setTool(Tool.HAND);
        hud.dragQuestMenu(this, ui, input.clicked(), input.mouseDown());
        boolean wheelUsed = input.wheel() !=0 && ui != null && hud.scrollQuestMenu(this, ui.x, ui.y, input.wheel());
        if (input.wheel() != 0 && !wheelUsed) {
            Tool[] t = Tool.values();
            setTool(t[Math.floorMod(tool.ordinal() + Integer.signum(input.wheel()), t.length)]);
        }

        hud.hoverBag(ui != null && hud.bagAt(ui.x, ui.y));
        boolean bagClicked = input.clicked() && ui != null && hud.bagAt(ui.x, ui.y);
        if (input.clicked()) {
            int slot = ui == null ? -1 : hud.toolSlotAt(ui.x, ui.y);
            if (bagClicked) {
                inventoryUi.open();
                state = State.INVENTORY;
            }
            else if (slot >= 0) setTool(Tool.values()[slot]);
            else if (ui != null && hud.clickQuestMenu(this, ui.x, ui.y)) {}
            else if (ui != null && !hud.isClickOnNpcPrompt(ui.x, ui.y)) pilot.click(this, ui);
        }
        if (input.anyPressed(KeyEvent.VK_TAB, KeyEvent.VK_Q)) {
            CropType[] c = CropType.values();
            int dir = input.isDown(KeyEvent.VK_SHIFT) ? -1 : 1;
            seed = c[Math.floorMod(seed.ordinal() + dir, c.length)];
            setTool(Tool.SEED);
        }
        if (input.pressed(KeyEvent.VK_I)) {
            inventoryUi.open();
            state = State.INVENTORY;
        }
        if (input.pressed(KeyEvent.VK_H)) hud.showHelp = !hud.showHelp;
        if(input.pressed(KeyEvent.VK_J)) hud.toggleQuestMenu();
        if (input.pressed(KeyEvent.VK_F)) Actions.eat(this);
        if (input.pressed(KeyEvent.VK_F5)) saveGame(true);

        findNearby();
        if (input.pressed(KeyEvent.VK_SPACE)) Actions.useTool(this);
        boolean interact = input.pressed(KeyEvent.VK_E) 
            || (input.clicked() && ui != null && hud.isClickOnNpcPrompt(ui.x, ui.y));
        if (interact && nearby != null) nearby.interact(this);

        if (clock.isDayOver()) {
            hud.toast("Đã quá khuya, bạn ngất đi vì kiệt sức...");
            startSleep(true);
        }
    }

    private void findNearby() {
        List<Interactable> all = new ArrayList<>(world.npcs);
        all.addAll(world.animals);
        all.addAll(world.fixed);
        Rectangle2D r = player.interactRect();
        Interactable best = null;
        String bestText = null;
        double bd = 1e9;
        for (Interactable it : all) {
            Rectangle2D b = it.interactBounds();
            if (!b.intersects(r)) continue;
            String txt = it.prompt(this);
            if (txt == null) continue;
            double d = Point2D.distance(player.x, player.y, b.getCenterX(), b.getCenterY());
            if (d < bd) {
                bd = d;
                best = it;
                bestText = txt;
            }
        }
        nearby = best;
        nearbyText = bestText;
    }

    private void startSleep(boolean faint) {
        state = State.SLEEP;
        sleepT = 0;
        slept = false;
        passedOut = faint;
        morningAt = Double.MAX_VALUE;
        brightenAt = Double.MAX_VALUE;
        morningPlayed = false;
        Bgm.setVolume(Bgm.VOLUME * 0.5);
        Sfx.doorClose();
    }

    private void updateSleep(double dt) {
        sleepT += dt;
        if (!slept && sleepT >= 1.0) {
            slept = true;
            Bgm.stop();
            newDay();
            double door = Math.max(0.2, Sfx.durationMs("doorOpen") / 1000.0);
            morningAt = 1.0 + MORNING_BLACK;
            brightenAt = morningAt + door;
        }
        if (!morningPlayed && sleepT >= morningAt) {
            morningPlayed = true;
            Sfx.doorOpen();
            Sfx.beginDay();
        }
        if (sleepT >= brightenAt + 1.0) {
            state = State.PLAY;
            Bgm.setVolume(Bgm.VOLUME);
            bgmTrack = null;
        }
    }

    private String bgmTrackForNow() {
        double h = clock.hour() % 24;
        boolean day = h >= 6 && h < 18.5;
        boolean rain = weather == Weather.RAINY;
        if (day) return rain ? "dayRainTime" : "dayTime";
        return rain ? "nightRainTime" : "nightTime";
    }

    private void updateBgm() {
        if (state == State.TITLE || state == State.SLEEP) return;
        String track = bgmTrackForNow();
        if (track.equals(bgmTrack)) return;
        bgmTrack = track;
        Bgm.start(track);
    }

    private void newDay() {
        clock.nextDay();
        boolean rain = clock.day() >= 2 && rnd.nextDouble() < 0.28;
        weather = rain ? Weather.RAINY : Weather.SUNNY;
        world.nextDay(rain);
        inv.resetCasts();
        board.newDay(this);
        for (Npc n : world.npcs) if (n.quest == null || !n.accepted) n.rollQuest(this);
        player.x = 8 * 16;
        player.y = 10 * 16 + 6;
        player.facing = Direction.DOWN;
        int max = player.maxEnergy(level.level());
        player.energy = passedOut ? max * 0.6 : max;
        camera.snapTo(player.x, player.y - 10);
        int ripe = 0;
        for (Zone z : world.zones) {
            if (!z.unlocked) continue;
            for (int x = z.ix; x < z.ix + z.iw; x++)
                for (int y = z.iy; y < z.iy + z.ih; y++) {
                    Plot p = world.plotAt(x, y);
                    if (p != null && p.mature()) ripe++;
                }
        }
        hud.toast(rain ? "Ngày " + clock.day() + ": trời mưa, cây được tưới sẵn!" : "Ngày " + clock.day() + ": trời nắng đẹp.");
        if (ripe > 0) hud.toast("Có " + ripe + " cây đã chín, đi thu hoạch thôi!");
        int ready = 0;
        for (Animal a : world.animals) if (a.ready) ready++;
        if (ready > 0) hud.toast(ready + " vật nuôi có sản phẩm để thu.");
        if (inv.rod() > 0) hud.toast("Hôm nay bạn có " + Inventory.MAX_CASTS + " lượt câu cá.");
        saveGame(false);
    }
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int pw = Math.max(1, getWidth()), ph = Math.max(1, getHeight());
        double sc = Math.min(pw / (double) Const.UI_W, ph / (double) Const.UI_H);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, pw, ph);
        g.translate((pw - Const.UI_W * sc) / 2, (ph - Const.UI_H * sc) / 2);
        g.scale(sc, sc);
        g.setClip(0, 0, Const.UI_W, Const.UI_H);

        Graphics2D vg = view.createGraphics();
        vg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        renderWorld(vg);
        vg.dispose();
        g.drawImage(view, 0, 0, Const.UI_W, Const.UI_H, null);

        particles.renderTexts(g, camera.ix(), camera.iy());
        if (state != State.TITLE) hud.render(g, this);
        if (state == State.DIALOGUE) dialogue.render(g);
        if (state == State.SHOP) shopUi.render(g, this);
        if (state == State.BOARD) deliveryUi.render(g, this);
        if (state == State.INVENTORY) inventoryUi.render(g, this);
        if (state == State.FISHING) fishing.renderUi(g, this, time);
        if (state == State.SLEEP) renderSleep(g);
        if (state == State.TITLE) renderTitle(g);
    }

    private void renderWorld(Graphics2D g) {
        int cx = camera.ix(), cy = camera.iy();
        g.translate(-cx, -cy);
        world.renderGround(g, cx, cy, Const.VIEW_W, Const.VIEW_H, time);
        pilot.render(g, this);  

        drawList.clear();
        world.collect(drawList, cx, cy, Const.VIEW_W, Const.VIEW_H);
        drawList.addAll(world.npcs);
        drawList.addAll(world.animals);
        drawList.add(player);
        drawList.sort(Comparator.comparingDouble(Drawable::sortY));
        for (Drawable d : drawList) d.render(g);
        for (Npc n : world.npcs) n.renderBubble(g, this, time);
        for (Animal a : world.animals) a.renderStatus(g, time);
        fishing.renderWorld(g, this, time);
        delivery.renderWorld(g, this, time);
        particles.renderWorld(g);
        particles.renderLeaves(g);
        g.translate(cx, cy);

        renderLighting(g, cx, cy);
        if (weather == Weather.RAINY) {
            g.setColor(new Color(40, 55, 85, 55));
            g.fillRect(0, 0, Const.VIEW_W, Const.VIEW_H);
            particles.renderRain(g);
        }
        double nf = clock.nightFactor();
        if (nf > 0.1) {
            g.translate(-cx, -cy);
            particles.renderFireflies(g, nf);
            g.translate(cx, cy);
        }
    }

    // phủ màu theo giờ
    private void renderLighting(Graphics2D g, int cx, int cy) {
        int[] t = clock.tint();
        if (t[3] <= 0) return;
        double nf = clock.nightFactor();
        Graphics2D ng = nightLayer.createGraphics();
        ng.setComposite(AlphaComposite.Src);
        ng.setColor(new Color(t[0], t[1], t[2], t[3]));
        ng.fillRect(0, 0, Const.VIEW_W, Const.VIEW_H);
        List<Light> lights = new ArrayList<>(world.lights);
        lights.add(new Light(player.x, player.y - 8, 34));
        if (nf > 0.05) {
            ng.setComposite(AlphaComposite.DstOut);
            for (Light l : lights) {
                float rad = (float) l.radius;
                float lx = (float) (l.x - cx), ly = (float) (l.y - cy);
                if (lx + rad < 0 || ly + rad < 0 || lx - rad > Const.VIEW_W || ly - rad > Const.VIEW_H) continue;
                ng.setPaint(new RadialGradientPaint(lx, ly, rad, new float[]{0f, 0.55f, 1f},
                        new Color[]{new Color(255, 255, 255, (int) (235 * nf)), new Color(255, 255, 255, (int) (150 * nf)), new Color(255, 255, 255, 0)}));
                ng.fillOval((int) (lx - rad), (int) (ly - rad), (int) rad * 2, (int) rad * 2);
            }
        }
        ng.dispose();
        g.drawImage(nightLayer, 0, 0, null);
        if (nf > 0.05) {
            for (Light l : world.lights) {
                float rad = (float) l.radius * 0.8f;
                float lx = (float) (l.x - cx), ly = (float) (l.y - cy);
                if (lx + rad < 0 || ly + rad < 0 || lx - rad > Const.VIEW_W || ly - rad > Const.VIEW_H) continue;
                g.setPaint(new RadialGradientPaint(lx, ly, rad, new float[]{0f, 1f},
                        new Color[]{new Color(255, 190, 90, (int) (85 * nf)), new Color(255, 190, 90, 0)}));
                g.fillOval((int) (lx - rad), (int) (ly - rad), (int) rad * 2, (int) rad * 2);
            }
        }
    }

    private void renderSleep(Graphics2D g) {
        double a;
        if (sleepT < 1.0) a = sleepT;
        else if (sleepT < brightenAt) a = 1;
        else a = Math.max(0, 1 - (sleepT - brightenAt));
        g.setColor(new Color(10, 12, 30, (int) (255 * Math.min(1, a))));
        g.fillRect(0, 0, Const.UI_W, Const.UI_H);
        if (sleepT > 0.9 && sleepT < brightenAt) {
            Ui.centered(g, passedOut ? "Bạn tỉnh dậy trong nhà..." : "Zzz...", Const.UI_W / 2, Const.UI_H / 2 - 10, 34, Ui.TEXT_L);
            Ui.centered(g, "Ngày " + clock.day(), Const.UI_W / 2, Const.UI_H / 2 + 44, 44, new Color(0xFFE070));
        }
    }

    private void renderTitle(Graphics2D g) {
        g.setColor(new Color(20, 12, 6, 150));
        g.fillRect(0, 0, Const.UI_W, Const.UI_H);
        Ui.centered(g, "VƯỜN THU", Const.UI_W / 2, 92, 72, new Color(0xF5A030));
        Ui.centered(g, "Autumn Farm  -  Java OOP Project", Const.UI_W / 2, 128, 24, Ui.TEXT_L);
        hud.renderHelp(g, Const.UI_H / 2 + 50);
        if (titleMsg != null) Ui.centered(g, titleMsg, Const.UI_W / 2, Const.UI_H - 52, 22, new Color(0xFF8A7A));
        String prompt = hasSave ? "[E] Tiếp tục ván đã lưu      [N] Chơi mới" : "Nhấn  E  /  Space  để bắt đầu";
        if ((int) (time * 2) % 2 == 0) Ui.centered(g, prompt, Const.UI_W / 2, Const.UI_H - 14, 28, Color.WHITE);
    }

    public Point toUi(int px, int py) {
        int pw = Math.max(1, getWidth()), ph = Math.max(1, getHeight());
        double sc = Math.min(pw / (double) Const.UI_W, ph / (double) Const.UI_H);
        int x = (int) Math.floor((px - (pw - Const.UI_W * sc) / 2) / sc);
        int y = (int) Math.floor((py - (ph - Const.UI_H * sc) / 2) / sc);
        if (x < 0 || y < 0 || x >= Const.UI_W || y >= Const.UI_H) return null;
        return new Point(x, y);
    }
}
