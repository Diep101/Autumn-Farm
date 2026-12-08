package farm.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hiệu ứng âm thanh ngắn (SFX) phát bằng {@link Clip} để có độ trễ thấp.
 * <p>
 * Mỗi hiệu ứng được nạp <b>một lần</b> (file {@code sound/<tên>.wav}, thiếu file thì tự tổng hợp
 * tiếng kiểu 8-bit như cũ) rồi mở sẵn {@link Clip}; mỗi lần phát chỉ còn
 * {@code stop -> setFramePosition(0) -> start()}, không mở/đóng line, không {@code drain()},
 * không cần thread riêng cho từng tiếng.
 * <p>
 * Đo trên máy tham chiếu: từ lúc gọi tới lúc tiếng bắt đầu kêu ~35-40 ms
 * (kiểu cũ - mở {@code SourceDataLine} mới cho mỗi tiếng - là ~200-500 ms).
 * Riêng <b>tiếng đầu tiên sau khi mở game</b> có thể trễ vài trăm ms một lần, vì
 * DirectSound phải khởi động thiết bị; các tiếng sau đều nhanh.
 * <p>
 * Mỗi hiệu ứng giữ tối đa {@link #MAX_COPIES} bản sao để hai tiếng cùng loại chồng nhau được;
 * bấm dồn dập hơn nữa thì bản cũ được dùng lại, không bao giờ chặn vòng lặp game.
 * Nhạc nền dài, lặp liền mạch thì dùng {@link Bgm}.
 */
public final class Sfx {
    private Sfx() {}

    private static volatile boolean enabled = true;

    /** Số bản sao tối đa của CÙNG một hiệu ứng được kêu chồng lên nhau. */
    private static final int MAX_COPIES = 2;

    /** Hiệu ứng đã nạp sẵn: tên -> dữ liệu PCM + các Clip đang mở. */
    private static final Map<String, Effect> EFFECTS = new ConcurrentHashMap<>();

    /** Thread nạp file + mở Clip cho lần dùng đầu tiên (không block vòng lặp game). */
    private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sfx-load");
        t.setDaemon(true);
        return t;
    });

    // ================================================================== hiệu ứng

    // Mỗi hàm: play("tên file trong sound/", ...các nốt dự phòng khi thiếu file).
    public static void coin() { play("coin", 988, 60, 1319, 110); }
    public static void pick() { play("pick", 660, 50, 880, 70); }
    public static void till() { play("till", 0.4, 180, 50, 140, 60); }
    public static void water() { play("water", 500, 40, 420, 40, 520, 40); }
    public static void error() { play("error", 200, 120); }
    public static void levelUp() { play("levelUp", 523, 100, 659, 100, 784, 100, 1047, 220); }
    public static void plant() { play("plant", 330, 50, 440, 60); }
    public static void fishBite() { play("fishBite", 520, 40, 300, 90); }
    public static void FishHit() { play("FishHit", 880, 60, 1175, 90, 880, 60); }
    public static void fishEscape() { play("fishEscape", 200, 120); }
    public static void harvest() { play("harvest", 440, 50, 660, 70); }
    public static void beginDay() { play("beginDay", 523, 120, 659, 120, 784, 160); }
    public static void doorOpen() { play("doorOpen", 300, 60, 420, 90); }
    public static void doorClose() { play("doorClose", 260, 70, 170, 120); }
    public static void openUi() { play("openUi", 440, 50, 660, 70); }
    public static void closeUi() { play("closeUi", 440, 50, 330, 70); } 
    public static void toolSwap() { play("toolSwap", 440, 50, 330, 70); }
    

    /**
     * Phát hiệu ứng {@code name} ở âm lượng mặc định (1 = lớn nhất).
     *
     * @param notes cặp (tần số Hz, thời lượng ms) - chỉ dùng khi thiếu file
     */
    private static void play(String name, int... notes) {
        play(name, 1.0, notes);
    }

    /**
     * Phát hiệu ứng {@code name} với âm lượng 0..1.
     * <p>
     * Ví dụ: {@code play("error", 0.5, 200, 120)}, {@code play("coin", 988, 60, 1319, 110)}.
     *
     * @param volume 0 = im lặng, 1 = lớn nhất; ngoài khoảng này tự kẹp lại.
     *               Không truyền tham số này thì mặc định là 1
     * @param notes  cặp (tần số Hz, thời lượng ms) - chỉ dùng khi thiếu file
     */
    private static void play(String name, double volume, int... notes) {
        if (!enabled) return;
        double vol = clamp(volume);
        if (vol <= 0.0) return;
        Effect e = EFFECTS.get(name);
        if (e != null) {
            e.start(vol);                             // đường nhanh: chỉ start() một Clip đã mở sẵn
            return;
        }
        LOADER.execute(() -> {                        // lần đầu: nạp file + mở Clip ở thread riêng
            Effect made = EFFECTS.computeIfAbsent(name, n -> build(n, notes));
            if (made != null) made.start(vol);
        });
    }

    private static Effect build(String name, int[] notes) {
        WavFile.Sample s = WavFile.load("sound/" + name + ".wav");
        if (s == null) s = new WavFile.Sample(synth(notes), WavFile.PCM);   // không có file -> âm synth
        Effect e = new Effect(name, s);
        e.warm();                                  // mở sẵn Clip đầu tiên để tiếng đầu không phải chờ
        return e;
    }

    /** Nạp sẵn mọi hiệu ứng để tiếng đầu tiên cũng không phải chờ (gọi lúc mới vào game). */
    public static void preload() {
        LOADER.execute(() -> {
            warm("coin", new int[]{988, 60, 1319, 110});
            warm("pick", new int[]{660, 50, 880, 70});
            warm("till", new int[]{180, 50, 140, 60});
            warm("water", new int[]{500, 40, 420, 40, 520, 40});
            warm("error", new int[]{200, 120});
            warm("levelUp", new int[]{523, 100, 659, 100, 784, 100, 1047, 220});
            warm("plant", new int[]{330, 50, 440, 60});
            warm("fishBite", new int[]{520, 40, 300, 90});
            warm("FishHit", new int[]{880, 60, 1175, 90, 880, 60});
            warm("fishEscape", new int[]{200, 120});
            warm("harvest", new int[]{440, 50, 660, 70});
            warm("beginDay", new int[]{523, 120, 659, 120, 784, 160});
            warm("doorOpen", new int[]{300, 60, 420, 90});
            warm("doorClose", new int[]{260, 70, 170, 120});
            warm("openUi", new int[]{440, 50, 660, 70});
            warm("closeUi", new int[]{440, 50, 330, 70});
            warm("toolSwap", new int[]{440, 50, 330, 70});
        });
    }

    /**
     * Độ dài (ms) của một hiệu ứng - dùng để hẹn giờ cho khớp tiếng,
     * ví dụ chờ {@code doorOpen} kêu xong rồi mới cho màn hình sáng lên.
     * Nếu hiệu ứng chưa nạp thì nạp luôn tại đây (vài ms).
     *
     * @param notes cặp (tần số Hz, thời lượng ms) - chỉ dùng khi thiếu file
     * @return 0 nếu không có gì để phát
     */
    public static int durationMs(String name, int... notes) {
        Effect e = EFFECTS.computeIfAbsent(name, n -> build(n, notes));
        if (e.pcm.length == 0) return 0;
        return (int) Math.round(e.pcm.length / (double) e.format.getFrameSize()
                / e.format.getFrameRate() * 1000.0);
    }

    private static void warm(String name, int[] notes) {
        EFFECTS.computeIfAbsent(name, n -> build(n, notes));
    }

    /** Đóng hết Clip và xoá cache - gọi khi thay file âm thanh lúc đang chạy. */
    public static void reload() {
        for (Effect e : EFFECTS.values()) e.close();
        EFFECTS.clear();
    }

    /** Bật/tắt toàn bộ hiệu ứng (tắt thì các tiếng đang kêu cũng dừng). */
    public static void setEnabled(boolean on) {
        enabled = on;
        if (!on) for (Effect e : EFFECTS.values()) e.stopAll();
    }

    public static boolean isEnabled() {
        return enabled;
    }

    // ================================================================== một hiệu ứng

    /**
     * Dữ liệu PCM của một hiệu ứng + các Clip đã mở sẵn để phát lại ngay.
     * <p>
     * Âm lượng được <b>"nướng" thẳng vào mẫu</b> (không dùng {@code MASTER_GAIN}) nên mỗi mức
     * âm lượng có bộ mẫu + Clip riêng: phát tiếng này không thể làm to/nhỏ tiếng khác hay nhạc nền.
     */
    private static final class Effect {
        final String name;
        final byte[] pcm;                        // mẫu gốc ở âm lượng 1
        final AudioFormat format;
        final Map<Integer, List<Clip>> clipsByLevel = new HashMap<>();   // mức -> Clip
        final Map<Integer, byte[]> buffers = new HashMap<>();            // mức -> mẫu đã scale
        int next;

        Effect(String name, WavFile.Sample s) {
            this.name = name;
            this.pcm = s.pcm;
            this.format = s.format;
        }

        /** Mức âm lượng đã lượng tử hoá: 1..20 (bước 5%), 0 = tắt. */
        private static int level(double volume) {
            return (int) Math.round(Math.max(0.0, Math.min(1.0, volume)) * 20);
        }

        private List<Clip> clips(int level) {
            return clipsByLevel.computeIfAbsent(level, k -> new ArrayList<>(MAX_COPIES));
        }

        private byte[] data(int level) {
            return buffers.computeIfAbsent(level,
                    k -> k == 20 ? pcm : WavFile.scale(pcm, format, k / 20f));
        }

        /** Mở sẵn 1 Clip ở âm lượng mặc định (gọi lúc nạp) để lần phát đầu không phải chờ. */
        synchronized void warm() {
            if (pcm.length == 0) return;
            if (!clips(20).isEmpty()) return;
            try {
                Clip c = AudioSystem.getClip();
                byte[] d = data(20);
                c.open(format, d, 0, d.length);
                clips(20).add(c);
            } catch (Throwable ignored) {
                // thiết bị bận: sẽ thử mở lại ở lần phát sau
            }
        }

        synchronized void start(double volume) {
            if (pcm.length == 0) return;
            int level = level(volume);
            if (level <= 0) return;
            List<Clip> list = clips(level);
            Clip clip = pick(list, data(level));
            if (clip == null) return;
            clip.stop();
            clip.setFramePosition(0);
            clip.start();                             // không block, không cần thread riêng
        }

        /** Clip rảnh -> dùng; chưa đủ bản sao -> mở thêm; hết -> dùng lại bản cũ. */
        private Clip pick(List<Clip> list, byte[] data) {
            for (Clip c : list) if (!c.isRunning()) return c;
            if (list.size() < MAX_COPIES) {
                try {
                    Clip c = AudioSystem.getClip();
                    c.open(format, data, 0, data.length);
                    list.add(c);
                    return c;
                } catch (Throwable t) {
                    // thiết bị bận / hết line: bỏ qua tiếng này
                }
            }
            if (list.isEmpty()) return null;
            return list.get(next++ % list.size());
        }

        synchronized void stopAll() {
            for (List<Clip> list : clipsByLevel.values()) {
                for (Clip c : list) {
                    try { c.stop(); } catch (Throwable ignored) { }
                }
            }
        }

        synchronized void close() {
            for (List<Clip> list : clipsByLevel.values()) {
                for (Clip c : list) {
                    try { c.stop(); } catch (Throwable ignored) { }
                    try { c.close(); } catch (Throwable ignored) { }
                }
            }
            clipsByLevel.clear();
            buffers.clear();
        }
    }

    // ================================================================== âm synth dự phòng

    /** Tổng hợp âm 16-bit mono từ các cặp (tần số Hz, thời lượng ms) - dùng khi thiếu file. */
    private static byte[] synth(int[] notes) {
        float rate = WavFile.RATE;
        int total = 0;
        for (int i = 1; i < notes.length; i += 2) total += (int) (rate * notes[i] / 1000);
        if (total <= 0) return new byte[0];
        byte[] buf = new byte[total * 2];
        int pos = 0;
        for (int i = 0; i + 1 < notes.length; i += 2) {
            int n = (int) (rate * notes[i + 1] / 1000);
            for (int s = 0; s < n; s++) {
                double env = 1.0 - (double) s / n;
                double sine = Math.sin(2 * Math.PI * notes[i] * s / rate);
                double v = Math.signum(sine) * 0.5 + sine * 0.5;
                short sample = (short) (v * env * 45 * 256);
                buf[pos++] = (byte) (sample & 0xFF);
                buf[pos++] = (byte) (sample >> 8);
            }
        }
        return buf;
    }

    private static double clamp(double v) {
        if (Double.isNaN(v)) return 0.0;
        return Math.max(0.0, Math.min(1.0, v));
    }
}
