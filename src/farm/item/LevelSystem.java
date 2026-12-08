package farm.item;

import farm.core.Const;

public class LevelSystem {
    private int level = 1;
    private int xp;

    public int level() { return level; }

    public int xp() { return xp; }

    public static int xpForNext(int level) { return 50 + (level - 1) * 40; }

    public int xpToNext() { return xpForNext(level); }

    public void set(int level, int xp) {
        this.level = Math.max(1, Math.min(Const.MAX_LEVEL, level));
        this.xp = Math.max(0, xp);
    }

    public boolean maxed() { return level >= Const.MAX_LEVEL; }

    public int addXp(int amount) {
        if (maxed()) return 0;
        xp += amount;
        int gained = 0;
        while (!maxed() && xp >= xpToNext()) {
            xp -= xpToNext();
            level++;
            gained++;
        }
        if (maxed()) xp = 0;
        return gained;
    }
}
