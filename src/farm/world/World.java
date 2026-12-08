package farm.world;

import farm.core.Const;
import farm.core.Game;
import farm.core.Interactable;
import farm.entity.Animal;
import farm.entity.Npc;
import farm.entity.Shopkeeper;
import farm.gfx.*;
import farm.item.CropType;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
 
public class World {
    public static final int W = Const.MAP_W, H = Const.MAP_H;
    public static final int HOUSE_X = 4, HOUSE_Y = 3, SHOP_X = 22, SHOP_Y = 3;

    public final TileType[][] tiles = new TileType[W][H];
    private final boolean[][] solid = new boolean[W][H];
    private final boolean[][] noDecor = new boolean[W][H];
    private final Plot[][] plots = new Plot[W][H];
    private final Zone[][] zoneMap = new Zone[W][H];
    private final boolean[][] ringMap = new boolean[W][H];

    public final List<Zone> zones = new ArrayList<>();
    public final List<Prop> props = new ArrayList<>();
    public final List<Light> lights = new ArrayList<>();
    public final List<Npc> npcs = new ArrayList<>();
    public final List<Animal> animals = new ArrayList<>();
    public final List<Trough> troughs = new ArrayList<>();
    public final List<Interactable> fixed = new ArrayList<>();
    public Shopkeeper shopkeeper;
    public BufferedImage terrain;

    private Rectangle2D coopHut;

    public World() {
        for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) tiles[x][y] = TileType.GRASS;
        buildZones();
        buildPaths();
        buildGround();
        buildBuildings();
        buildDelivery();
        buildFishing();
        buildZoneContent();
        buildDecor();
        buildNpcs();
        terrain = Terrain.render(tiles, noDecor, 20261);
    }
 
    private void buildZones() {
        zones.add(new Zone(Zone.Id.FIELD1, "Ruộng nhỏ", "Khu ruộng đầu tiên của bạn.", Zone.Kind.FIELD, 7, 16, 6, 4, 0, 1));
        zones.add(new Zone(Zone.Id.FIELD2, "Ruộng lớn", "Thêm 24 ô đất để trồng nhiều hơn.", Zone.Kind.FIELD, 16, 16, 6, 4, 250, 2));
        zones.add(new Zone(Zone.Id.ORCHARD, "Vườn cây ăn quả", "Trồng táo và cam - cây cho quả lâu năm.", Zone.Kind.ORCHARD, 26, 16, 8, 6, 450, 3));
        zones.add(new Zone(Zone.Id.COOP, "Chuồng gà", "Nuôi gà để lấy trứng mỗi ngày.", Zone.Kind.PEN, 16, 26, 6, 5, 200, 2));
        zones.add(new Zone(Zone.Id.SHEEP, "Bãi chăn cừu", "Nuôi cừu để lấy len.", Zone.Kind.PEN, 5, 26, 8, 5, 700, 4));
        zones.add(new Zone(Zone.Id.BARN, "Chuồng bò", "Nuôi bò để vắt sữa.", Zone.Kind.PEN, 26, 26, 10, 5, 1000, 5));
        for (Zone z : zones) {
            for (int x = z.ix - 1; x <= z.ix + z.iw; x++) {
                for (int y = z.iy - 1; y <= z.iy + z.ih; y++) {
                    if (z.kind != Zone.Kind.PEN) noDecor[x][y] = true;
                    if (z.inside(x, y)) zoneMap[x][y] = z;
                    ringMap[x][y] = true;
                }
            }
        }
    }

    public Zone zone(Zone.Id id) {
        for (Zone z : zones) if (z.id == id) return z;
        throw new IllegalArgumentException();
    }

    private void path(int x, int y, int w, int h) {
        for (int i = x; i < x + w; i++)
            for (int j = y; j < y + h; j++)
                if (i >= 0 && j >= 0 && i < W && j < H) tiles[i][j] = TileType.PATH;
    }

    private void buildPaths() {
        path(0, 11, W, 2);                
        path(7, 9, 2, 2);                  
        path(23, 9, 6, 2);                   
        path(13, 11, 8, 3);                  
        for (Zone z : zones) if (z.iy < 26) path(z.gateX(), 13, 2, 2);    
        path(23, 13, 2, 12);                
        path(8, 23, 24, 2);                     
        path(39, 13, 2, 3);                
        path(29, 9, 8, 2);
    }

    private void blob(double cx, double cy, double rx, double ry, TileType t, long seed) {
        Random r = new Random(seed);
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                double dx = (x - cx) / rx, dy = (y - cy) / ry;
                if (dx * dx + dy * dy <= 1.0 + (r.nextDouble() - 0.5) * 0.35 && tiles[x][y] == TileType.GRASS && zoneMap[x][y] == null) {
                    tiles[x][y] = t;
                    solid[x][y] = t == TileType.WATER;
                    noDecor[x][y] = true;
                }
            }
        }
    }

    private void buildGround() {
        blob(40, 18.5, 5.0, 4.0, TileType.WATER, 21);  
        blob(6, 37, 5.5, 3.6, TileType.HAY, 12);
        blob(46, 36, 3.0, 3.0, TileType.HAY, 13);
        blob(31, 37, 4.5, 2.8, TileType.HAY, 14);
        blob(3, 24, 2.6, 3.6, TileType.HAY, 15);
        blob(45, 27, 2.0, 2.5, TileType.HAY, 16);
    }

    private void buildBuildings() {
        BufferedImage house = WorldSprites.house();
        int hx = HOUSE_X * 16, hy = HOUSE_Y * 16;
        props.add(new Prop(house, hx, hy, hy + 96 - 2));
        fillSolid(HOUSE_X, HOUSE_Y, 8, 6);
        lights.add(new Light(hx + 29, hy + 66, 40));
        lights.add(new Light(hx + 101, hy + 66, 40));
        fixed.add(new Interactable() {
            @Override public Rectangle2D interactBounds() { return new Rectangle2D.Double(hx + 44, hy + 92, 40, 26); }
            @Override public String prompt(Game g) { return "Vào nhà đi ngủ (sang ngày mới)"; }
            @Override public void interact(Game g) { g.askSleep(); }
        });

        int sx = SHOP_X * 16, sy = SHOP_Y * 16;
        props.add(new Prop(WorldSprites.shopBack(), sx, sy, sy + 60));
        props.add(new Prop(WorldSprites.shopFront(), sx, sy, sy + 96 - 3));
        fillSolid(SHOP_X, SHOP_Y, 8, 6);
        lights.add(new Light(sx + 64, sy + 66, 56));
        Rectangle2D counter = new Rectangle2D.Double(sx + 16, sy + 88, 96, 26);
        shopkeeper = new Shopkeeper(sx + 64, sy + 75, counter);
        npcs.add(shopkeeper);
    }

    // bến gỗ
    private void buildFishing() {
        for (int x = 39; x <= 40; x++) for (int y = 16; y <= 17; y++) solid[x][y] = false;    
        for (int x = 38; x <= 41; x++) solid[x][18] = false;                                    
        props.add(new Prop(FishingSprites.pier(), 38 * 16, 16 * 16, 16 * 16));
        BufferedImage stall = FishingSprites.stall();
        props.add(new Prop(stall, 36 * 16, 15 * 16 - stall.getHeight(), 15 * 16 - 2));
        fillSolid(36, 13, 2, 2);
        fixed.add(new FishingSpot.Pier());
        fixed.add(new FishingSpot.Stall());
    }

    private void buildDelivery(){
        props.add(new Prop(DeliverySprites.stall(), 33* 16, 9*16-64, 9*16 -2));
        fillSolid(33, 5, 4, 4);
        fixed.add(new DeliverySpot());
        lights.add(new Light(35*16, 8*16, 44));
    }

    private void fillSolid(int x, int y, int w, int h) {
        for (int i = x; i < x + w; i++)
            for (int j = y; j < y + h; j++) {
                solid[i][j] = true;
                noDecor[i][j] = true;
            }
    }

    private void buildZoneContent() {
        for (Zone z : zones) {
            for (int x = z.ix - 1; x <= z.ix + z.iw; x++) {
                for (int y = z.iy - 1; y <= z.iy + z.ih; y++) {
                    if (!z.onRing(x, y)) continue;

                    int left = z.ix - 1, right = z.ix + z.iw, top = z.iy - 1;
                    boolean vertical = (x == left || x == right) && y > top && y < z.iy + z.ih;
                    boolean besideGate = y == top && x != left && x != right
                            && (x == z.gateX() - 1 || x == z.gateX() + 2);
                    BufferedImage f;
                    if (vertical) f = WorldSprites.fenceV();
                    else if (x == left || x == right)                    
                        f = WorldSprites.cornerFence((y == top ? 1 : 3) + (x == right ? 1 : 0));
                    else f = WorldSprites.fenceH();

                    Prop p = new Prop(f, x * 16 + 8 - f.getWidth() / 2, (y + 1) * 16 - f.getHeight(), (y + 1) * 16 - 2);
                    if (z.isGate(x, y) || besideGate) p.showIf(() -> !z.unlocked);   
                    props.add(p);
                    if (besideGate) {
                        BufferedImage c = WorldSprites.gateFence(x > z.gateX());
                        props.add(new Prop(c, x * 16 + 8 - c.getWidth() / 2, (y + 1) * 16 - c.getHeight(), (y + 1) * 16 - 2)
                                .showIf(() -> z.unlocked));
                    }
                    solid[x][y] = !z.isGate(x, y) || !z.unlocked;
                }
            }
            if (z.kind != Zone.Kind.PEN) {
                for (int x = z.ix; x < z.ix + z.iw; x++) {
                    for (int y = z.iy; y < z.iy + z.ih; y++) {
                        if (z.kind == Zone.Kind.FIELD) plots[x][y] = new Plot(false);
                        else if ((x - z.ix) % 2 == 1 && (y - z.iy) % 2 == 1) plots[x][y] = new Plot(true);
                    }
                }
            }
           
            BufferedImage sign = WorldSprites.lockSign();
            int gx = (z.gateX() + 1) * 16 - sign.getWidth() / 2;
            int gy = (z.gateY() + 1) * 16 + 1 - sign.getHeight();
            props.add(new Prop(sign, gx, gy, (z.gateY() + 1) * 16 + 1).showIf(() -> !z.unlocked));
            fixed.add(new LockSign(z));
        }
        
        Zone coop = zone(Zone.Id.COOP);
        BufferedImage hut = WorldSprites.hut();
        int hx = (coop.ix + 3) * 16, hy = coop.iy * 16;
        props.add(new Prop(hut, hx, hy, hy + 38 - 2));
        fillSolid(coop.ix + 3, coop.iy, 3, 3);
        coopHut = new Rectangle2D.Double(hx - 4, hy - 4, 56, 50);
         
        for (Zone.Id id : new Zone.Id[]{Zone.Id.COOP, Zone.Id.SHEEP, Zone.Id.BARN}) {
            Zone pen = zone(id);
            int tx = pen.ix + (id == Zone.Id.COOP ? 0 : 1), ty = pen.iy + pen.ih - 2;
            Trough t = new Trough(pen, tx, ty);
            troughs.add(t);
            fixed.add(t);
            fillSolid(tx, ty, 2, 1);
        }
        
        Zone barn = zone(Zone.Id.BARN);
        for (int x = barn.ix + barn.iw - 2; x < barn.ix + barn.iw; x++)
            for (int y = barn.iy + barn.ih - 2; y < barn.iy + barn.ih; y++) tiles[x][y] = TileType.HAY;
    }

    private void prop(BufferedImage im, int tx, int ty, boolean isSolid) {
        props.add(Prop.onTile(im, tx, ty));
        if (isSolid) solid[tx][ty] = true;
    }

    private void buildDecor() {
        prop(WorldSprites.crate(), 20, 8, true);
        prop(WorldSprites.crate(), 21, 8, true);
        prop(WorldSprites.barrel(), 21, 7, true);
        prop(WorldSprites.barrel(), 30, 8, true);
        prop(WorldSprites.crate(), 31, 8, true);
        prop(WorldSprites.pot(3), 30, 9, true);
        prop(WorldSprites.pot(1), 21, 9, true);
        prop(WorldSprites.pot(0), 3, 8, true);
        prop(WorldSprites.pot(3), 12, 8, true);
        prop(WorldSprites.barrel(), 12, 7, true);
        prop(WorldSprites.pot(2), 6, 9, true);
        prop(WorldSprites.pot(1), 9, 9, true);
         
        int[][] lamps = {{13, 10}, {21, 10}, {32, 10}, {44, 10}, {3, 10}, {12, 14}, {21, 14}};
        for (int[] l : lamps) {
            props.add(Prop.onTile(WorldSprites.lamp(), l[0], l[1]));
            lights.add(new Light(l[0] * 16 + 8, (l[1] + 1) * 16 - 26, 46));
        }
         
        boolean[][] reserved = new boolean[W][H];
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                boolean near = false;
                for (int i = -1; i <= 1 && !near; i++)
                    for (int j = -1; j <= 1; j++) {
                        int a = x + i, b = y + j;
                        if (a >= 0 && b >= 0 && a < W && b < H && (tiles[a][b] != TileType.GRASS || ringMap[a][b] || noDecor[a][b])) near = true;
                    }
                reserved[x][y] = near || solid[x][y];
            }
        }
        Random r = new Random(77);
        boolean[][] treeAt = new boolean[W][H];
        int[] variants = {0, 1, 2, 0, 1, 3};
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (reserved[x][y] || tiles[x][y] != TileType.GRASS) continue;
                int edge = Math.min(Math.min(x, y), Math.min(W - 1 - x, H - 1 - y));
                double p = edge < 3 ? 0.42 : edge < 6 ? 0.12 : 0.035;
                if (y < 10 && x > 12 && x < 21) p = 0.02;
                if (r.nextDouble() >= p) continue;
                boolean clash = false;
                for (int i = -1; i <= 1; i++)
                    for (int j = -1; j <= 1; j++) {
                        int a = x + i, b = y + j;
                        if (a >= 0 && b >= 0 && a < W && b < H && treeAt[a][b]) clash = true;
                    }
                if (clash) continue;
                treeAt[x][y] = true;
                BufferedImage t = Sprites.bigTree(variants[r.nextInt(variants.length)]);
                props.add(new Prop(t, x * 16 + 8 - t.getWidth() / 2, (y + 1) * 16 + 2 - t.getHeight(), (y + 1) * 16 - 4));
                solid[x][y] = true;
            }
        }
    }

    private void buildNpcs() {
        npcs.add(new Npc("Bác Tư", new Look(0x000000, 0xE8B080, 0x3A7A4A, 0x5A4A3A, 0x3A2A1E).style(Look.Hair.BALD).accent(0xD8342A),
                17 * 16, 12 * 16 + 8, 5,
                "Mùa thu này lá vàng đẹp quá, phải không?", "Cây cối thích được tưới mỗi ngày đấy.",
                "Ngày xưa bác cũng chỉ có một mảnh ruộng nhỏ như cháu thôi."));
        npcs.add(new Npc("Cô Mai", new Look(0x8A4A22, 0xF0C090, 0xE07A9A, 0xE07A9A, 0x5A3A2A).style(Look.Hair.LONG).dress(),
                34 * 16, 12 * 16, 4,
                "Trời hôm nay thật dễ chịu!", "Nghe nói cửa hàng của Lyra có bán cây giống táo đấy.",
                "Trứng gà tươi là ngon nhất!"));
        npcs.add(new Npc("Chú Ba", new Look(0xB0B0B0, 0xE8B080, 0x5A7AC8, 0x4A4A5A, 0x3A2A1E).glasses(),
                41 * 16, 12 * 16 + 8, 4,
                "Muốn lên cấp nhanh thì cứ chăm chỉ thu hoạch nhé.", "Ban đêm nhớ mang đèn... à, làng có đèn đường rồi.",
                "Mưa là món quà của trời - cây được tưới miễn phí!"));
    } 

    public boolean solid(int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= W || ty >= H) return true;
        if (solid[tx][ty]) return true;
        Plot p = plots[tx][ty];
        return p != null && p.treeSlot && p.crop != null;
    }
 
    public boolean blocked(double x, double y, double hw, double h) {
        int x0 = (int) Math.floor((x - hw) / 16), x1 = (int) Math.floor((x + hw - 0.001) / 16);
        int y0 = (int) Math.floor((y - h) / 16), y1 = (int) Math.floor((y - 0.001) / 16);
        for (int i = x0; i <= x1; i++) for (int j = y0; j <= y1; j++) if (solid(i, j)) return true;
        return false;
    }

    public Zone zoneAt(int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= W || ty >= H) return null;
        return zoneMap[tx][ty];
    }
 
    public Plot plotAt(int tx, int ty) {
        if (tx < 0 || ty < 0 || tx >= W || ty >= H) return null;
        Zone z = zoneMap[tx][ty];
        return z != null && z.unlocked ? plots[tx][ty] : null;
    }

    public Trough troughOf(Zone z) {
        for (Trough t : troughs) if (t.zone == z) return t;
        return null;
    }

    public int animalCount(Animal.Kind k) {
        int n = 0;
        for (Animal a : animals) if (a.kind == k) n++;
        return n;
    }
 
    public Animal spawnAnimal(Animal.Kind k) {
        Animal a = new Animal(k, zone(k.pen()), k == Animal.Kind.CHICKEN ? coopHut : null);
        a.trough = troughOf(a.zone);
        animals.add(a);
        return a;
    }
 
    public void restoreUnlock(Zone z) {
        z.unlocked = true;
        for (int x = z.gateX(); x <= z.gateX() + 1; x++) solid[x][z.gateY()] = false;
    }

    public boolean addAnimal(Animal.Kind k, boolean checkCap) {
        Zone z = zone(k.pen());
        if (checkCap && animalCount(k) >= z.animalCap()) return false;
        Animal a = new Animal(k, z, k == Animal.Kind.CHICKEN ? coopHut : null);
        a.trough = troughOf(z);
        animals.add(a);
        return true;
    }

    public void unlock(Zone z) {
        z.unlocked = true;
        for (int x = z.gateX(); x <= z.gateX() + 1; x++) solid[x][z.gateY()] = false;
        if (z.id == Zone.Id.COOP) addAnimal(Animal.Kind.CHICKEN, false);  
    }

    public void nextDay(boolean rain) {
        for (int x = 0; x < W; x++)
            for (int y = 0; y < H; y++) {
                Plot p = plots[x][y];
                if (p != null && zoneMap[x][y].unlocked) p.nextDay(rain);
            }
        for (Animal a : animals) a.nextDay();
    }
 
    public void renderGround(Graphics2D g, int vx, int vy, int vw, int vh, double time) {
        int x0 = Math.max(0, vx), y0 = Math.max(0, vy);
        int x1 = Math.min(terrain.getWidth(), vx + vw), y1 = Math.min(terrain.getHeight(), vy + vh);
        g.drawImage(terrain, x0, y0, x1, y1, x0, y0, x1, y1, null);
        Terrain.animateWater(g, tiles, vx / 16, vy / 16, (vx + vw) / 16, (vy + vh) / 16, time);

        int tx0 = Math.max(0, vx / 16 - 1), ty0 = Math.max(0, vy / 16 - 1);
        int tx1 = Math.min(W - 1, (vx + vw) / 16 + 1), ty1 = Math.min(H - 1, (vy + vh) / 16 + 1);
        for (Zone z : zones) {
            if (!z.unlocked) {
                g.setColor(new Color(40, 60, 20, 95));
                Rectangle2D r = z.pixels();
                g.fillRect((int) r.getX(), (int) r.getY(), (int) r.getWidth(), (int) r.getHeight());
            }
        }
        for (int x = tx0; x <= tx1; x++) {
            for (int y = ty0; y <= ty1; y++) {
                Plot p = plots[x][y];
                if (p == null || !zoneMap[x][y].unlocked) continue;
                int px = x * 16, py = y * 16;
                if (p.treeSlot) {
                    g.drawImage(WorldSprites.soil(p.watered), px, py, null);
                    if (p.crop == null) g.drawImage(WorldSprites.mound(), px, py, null);
                } else if (!p.tilled) {
                    g.setColor(new Color(110, 80, 30, 34));
                    g.fillRect(px + 1, py + 1, 14, 14);
                } else {
                    g.drawImage(WorldSprites.soil(p.watered), px, py, null);
                    if (p.crop != null) g.drawImage(Sprites.crop(p.crop, p.stage()), px, py, null);
                }
            }
        }
    }
 
    public void collect(List<Drawable> out, int vx, int vy, int vw, int vh) {
        for (Prop p : props) if (p.visible.getAsBoolean() && p.overlaps(vx, vy, vw, vh)) out.add(p);
        for (Trough t : troughs) if (t.zone.unlocked) out.add(t);
        int tx0 = Math.max(0, vx / 16 - 2), ty0 = Math.max(0, vy / 16 - 1);
        int tx1 = Math.min(W - 1, (vx + vw) / 16 + 2), ty1 = Math.min(H - 1, (vy + vh) / 16 + 3);
        for (int x = tx0; x <= tx1; x++) {
            for (int y = ty0; y <= ty1; y++) {
                Plot p = plots[x][y];
                if (p == null || !p.treeSlot || p.crop == null || !zoneMap[x][y].unlocked) continue;
                BufferedImage im = Sprites.fruitTree(p.crop, p.stage());
                int ix = x * 16 + 8 - im.getWidth() / 2, iy = (y + 1) * 16 - im.getHeight() + 1;
                double sortY = (y + 1) * 16 - 3;
                out.add(new SimpleDrawable(sortY, g -> g.drawImage(im, ix, iy, null)));
            }
        }
    }
}
