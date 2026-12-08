package farm.core;

import farm.entity.Animal;
import farm.entity.Npc;
import farm.item.CropType;
import farm.item.Inventory;
import farm.item.Product;
import farm.item.Quest;
import farm.item.Tool;
import farm.world.Plot;
import farm.world.Trough;
import farm.world.World;
import farm.world.Zone;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class SaveGame {
    private SaveGame() {}

    private static final int VERSION = 1;

    public static Path file() {
        return Paths.get(System.getProperty("user.home"), ".autumnfarm", "save.properties");
    }

    public static boolean exists() { return Files.isRegularFile(file()); }

    public static void backup() {
        try {
            if (exists()) Files.copy(file(), file().resolveSibling("save.bak.properties"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {

        }
    }

    public static void save(Game g) throws IOException {
        Properties p = new Properties();
        p.setProperty("version", String.valueOf(VERSION));
        p.setProperty("day", String.valueOf(g.clock.day()));
        p.setProperty("hour", String.valueOf(g.clock.hour()));
        p.setProperty("weather", g.weather.name());

        p.setProperty("gold", String.valueOf(g.inv.gold()));
        p.setProperty("feed", String.valueOf(g.inv.feed()));
        for (Product pr : Product.values()) p.setProperty("product." + pr.name(), String.valueOf(g.inv.count(pr)));
        p.setProperty("fish.rod", String.valueOf(g.inv.rod()));
        p.setProperty("fish.bait", String.valueOf(g.inv.bait()));
        p.setProperty("fish.casts", String.valueOf(g.inv.casts()));
        for (CropType c : CropType.values()) p.setProperty("seedcount." + c.name(), String.valueOf(g.inv.seeds(c)));

        p.setProperty("level", String.valueOf(g.level.level()));
        p.setProperty("xp", String.valueOf(g.level.xp()));

        p.setProperty("player.x", String.valueOf(g.player.x));
        p.setProperty("player.y", String.valueOf(g.player.y));
        p.setProperty("player.facing", g.player.facing.name());
        p.setProperty("player.energy", String.valueOf(g.player.energy));
        p.setProperty("tool", g.tool.name());
        p.setProperty("seed", g.seed.name());

        for (Zone z : g.world.zones) p.setProperty("zone." + z.id.name(), String.valueOf(z.unlocked));

        for (int x = 0; x < World.W; x++) {
            for (int y = 0; y < World.H; y++) {
                Plot pl = g.world.plotAt(x, y);
                if (pl == null || !(pl.tilled && !pl.treeSlot || pl.crop != null || pl.watered)) continue;
                p.setProperty("plot." + x + "." + y, (pl.tilled ? 1 : 0) + "," + (pl.watered ? 1 : 0) + ","
                        + (pl.crop == null ? "-" : pl.crop.name()) + "," + pl.progress);
            }
        }

        p.setProperty("animals", String.valueOf(g.world.animals.size()));
        for (int i = 0; i < g.world.animals.size(); i++) {
            Animal a = g.world.animals.get(i);
            p.setProperty("animal." + i, a.kind.name() + "," + a.x + "," + a.y + "," + a.fed + "," + a.ready);
        }
        for (int i = 0; i < g.world.troughs.size(); i++) p.setProperty("trough." + i, String.valueOf(g.world.troughs.get(i).amount));

        for (int i = 0; i < g.world.npcs.size(); i++) {
            Npc n = g.world.npcs.get(i);
            if (n.quest == null) continue;
            p.setProperty("quest." + i, n.quest.product.name() + "," + n.quest.amount + "," + n.quest.gold + ","
                    + n.quest.xp + "," + n.accepted);
        }

        g.board.saveTo(p);

        Path f = file();
        Files.createDirectories(f.getParent());
        Path tmp = f.resolveSibling("save.tmp");
        try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            p.store(w, "Vuon Thu - Autumn Farm save");
        }
        Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
    }

    // load new game
    public static void load(Game g) throws IOException {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
            p.load(r);
        }
        if (Integer.parseInt(p.getProperty("version", "0")) != VERSION) throw new IOException("Sai phiên bản bản lưu");

        g.clock.setDay(Integer.parseInt(p.getProperty("day", "1")));
        g.clock.setHour(Double.parseDouble(p.getProperty("hour", "6")));
        g.weather = Weather.valueOf(p.getProperty("weather", "SUNNY"));

        g.inv.clear();
        g.inv.setGold(Integer.parseInt(p.getProperty("gold", "0")));
        g.inv.setFeed(Integer.parseInt(p.getProperty("feed", "0")));
        for (Product pr : Product.values()) g.inv.setCount(pr, Integer.parseInt(p.getProperty("product." + pr.name(), "0")));
        g.inv.setRod(Integer.parseInt(p.getProperty("fish.rod", "0")));        // bản lưu cũ chưa có -> mặc định
        g.inv.setBait(Integer.parseInt(p.getProperty("fish.bait", "0")));
        g.inv.setCasts(Integer.parseInt(p.getProperty("fish.casts", String.valueOf(Inventory.MAX_CASTS))));
        for (CropType c : CropType.values()) g.inv.setSeeds(c, Integer.parseInt(p.getProperty("seedcount." + c.name(), "0")));

        g.level.set(Integer.parseInt(p.getProperty("level", "1")), Integer.parseInt(p.getProperty("xp", "0")));

        for (Zone z : g.world.zones)
            if (Boolean.parseBoolean(p.getProperty("zone." + z.id.name(), "false")) && !z.unlocked) g.world.restoreUnlock(z);

        for (String key : p.stringPropertyNames()) {
            if (!key.startsWith("plot.")) continue;
            String[] k = key.split("\\.");
            Plot pl = g.world.plotAt(Integer.parseInt(k[1]), Integer.parseInt(k[2]));
            if (pl == null) continue;
            String[] v = p.getProperty(key).split(",");
            pl.tilled = pl.treeSlot || v[0].equals("1");
            pl.watered = v[1].equals("1");
            pl.crop = v[2].equals("-") ? null : CropType.valueOf(v[2]);
            pl.progress = Integer.parseInt(v[3]);
        }

        g.world.animals.clear();
        int n = Integer.parseInt(p.getProperty("animals", "0"));
        for (int i = 0; i < n; i++) {
            String[] v = p.getProperty("animal." + i).split(",");
            Animal a = g.world.spawnAnimal(Animal.Kind.valueOf(v[0]));
            double ax = Double.parseDouble(v[1]), ay = Double.parseDouble(v[2]);
            if (a.zone.pixels().contains(ax, ay)) {      // bản lưu cũ: chuồng đã dời -> giữ vị trí mới sinh trong chuồng
                a.x = ax;
                a.y = ay;
            }
            a.fed = Boolean.parseBoolean(v[3]);
            a.ready = Boolean.parseBoolean(v[4]);
        }

        for (int i = 0; i < g.world.troughs.size(); i++)
            g.world.troughs.get(i).amount = Math.max(0, Math.min(Trough.MAX, Integer.parseInt(p.getProperty("trough." + i, "0"))));

        for (int i = 0; i < g.world.npcs.size(); i++) {
            Npc npc = g.world.npcs.get(i);
            String q = p.getProperty("quest." + i);
            if (q == null) {
                if (!npc.isShopkeeper()) npc.quest = null;
                continue;
            }
            String[] v = q.split(",");
            npc.quest = new Quest(Product.valueOf(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]));
            npc.accepted = Boolean.parseBoolean(v[4]);
        }

        g.board.loadFrom(p);
        g.board.ensure(g);

        g.player.x = Double.parseDouble(p.getProperty("player.x"));
        g.player.y = Double.parseDouble(p.getProperty("player.y"));
        if (g.player.x < 0 || g.player.x >= World.W * 16 || g.player.y < 0 || g.player.y >= World.H * 16
                || g.world.solid((int) (g.player.x / 16), (int) ((g.player.y - 1) / 16))) {   // bản đồ đã thu hẹp/đổi chỗ
            g.player.x = 8 * 16;
            g.player.y = 10 * 16 + 6;
        }
        g.player.facing = Direction.valueOf(p.getProperty("player.facing", "DOWN"));
        g.player.energy = Double.parseDouble(p.getProperty("player.energy", "100"));
        g.tool = Tool.valueOf(p.getProperty("tool", "HOE"));
        g.seed = CropType.valueOf(p.getProperty("seed", "WHEAT"));
        g.camera.snapTo(g.player.x, g.player.y - 10);
    }
}
