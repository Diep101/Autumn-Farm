package farm.ui;

import farm.core.Const;
import farm.core.Input;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

// Hội thoại Npc
public class DialogueBox {
    private final String speaker;
    private final String[] lines;
    private final Runnable onYes;
    private int idx;
    private double shown;
    private boolean finished, yes;

    public DialogueBox(String speaker, String[] lines, Runnable onYes) {
        this.speaker = speaker;
        this.lines = lines;
        this.onYes = onYes;
    }

    public boolean finished() { return finished; }

    public boolean yes() { return yes; }

    public Runnable onYes() { return onYes; }

    public void update(double dt, Input in) {
        shown += dt * 55;
        String cur = lines[idx];
        boolean last = idx == lines.length - 1;
        if (in.nextDialogue()) {
            if (shown < cur.length()) shown = cur.length();
            else if (!last) {
                idx++;
                shown = 0;
            } else {
                yes = onYes != null;
                finished = true;
            }
        } else if (in.cancel()) {
            finished = true;
        }
    }

    private static List<String> wrap(Graphics2D g, String s, int size, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : s.split(" ")) {
            String test = line.length() == 0 ? w : line + " " + w;
            if (Ui.width(g, test, size) > maxW && line.length() > 0) {
                out.add(line.toString());
                line = new StringBuilder(w);
            } else line = new StringBuilder(test);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    public void render(Graphics2D g) {
        int w = Const.UI_W - 160, h = 190, x = 80, y = Const.UI_H - h - 30;
        Ui.panel(g, x, y, w, h);
        int nw = Math.max(150, Ui.width(g, speaker, 26) + 50);
        Ui.pill(g, x + 30, y - 22, nw, 44, Ui.GREEN);
        Ui.centered(g, speaker, x + 30 + nw / 2, y + 10, 26, Ui.TEXT_L);

        String cur = lines[idx];
        String vis = cur.substring(0, Math.min(cur.length(), (int) shown));
        List<String> full = wrap(g, cur, 27, w - 90);
        int drawn = 0, ty = y + 62;
        for (String ln : full) {
            int take = Math.max(0, Math.min(ln.length(), vis.length() - drawn));
            Ui.ink(g, ln.substring(0, take), x + 44, ty, 27, Ui.TEXT);
            drawn += ln.length() + 1;
            ty += 36;
        }
        boolean done = shown >= cur.length();
        if (done) {
            boolean last = idx == lines.length - 1;
            String hint = last && onYes != null ? "[E] Đồng ý    [Esc] Huỷ" : "[E] Tiếp tục ▼";
            Ui.ink(g, hint, x + w - 44 - Ui.width(g, hint, 20), y + h - 26, 20, Ui.BORDER);
        }
    }
}
