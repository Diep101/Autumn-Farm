package farm.audio;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Nhạc nền (BGM) lặp liền mạch.
 * <p>
 * File: {@code sound/bgm/<tên>.wav}, hoặc đường dẫn tương đối bên trong {@code sound/}
 * (ví dụ {@code Bgm.start("Enviroment/dayTime")} cho {@code sound/Enviroment/dayTime.wav}).
 * Mỗi lúc chỉ phát <b>một</b> bài; gọi {@link #start(String)} với bài khác sẽ thay bài đang phát.
 * <p>
 * Lặp bằng {@link Clip#loop(int)}: cả bài được nạp vào bộ nhớ và máy tự nối mẫu khi hết,
 * không phải "phát lại" từ đầu mỗi vòng. Điểm nối được <b>trộn chồng</b> sẵn khi nạp
 * ({@link #LOOP_CROSSFADE}) nên không nghe thấy chỗ hụt/cụp giữa hai vòng.
 * Gọi {@code start} đúng bài đang phát thì chỉ chỉnh âm lượng, không chơi lại từ đầu.
 * <p>
 * Mọi lệnh chạy trên thread riêng {@code "bgm"} nên không block vòng lặp game.
 * Ví dụ:
 * <pre>
 * Bgm.start("day");            // phát sound/bgm/day.wav, lặp mãi
 * Bgm.setVolume(0.4);          // chỉnh âm lượng khi đang phát
 * Bgm.start("night", 0.4);     // đổi bài, đặt âm lượng luôn
 * Bgm.stop();                  // tắt nhạc nền
 * </pre>
 */
public final class Bgm {
    private Bgm() {}

    /** Thư mục chứa nhạc nền, tính từ thư mục chạy game (cạnh run.bat / cạnh jar). */
    private static final String DIR = "sound/bgm/";

    /** Lệnh start/stop/setVolume chạy tuần tự trên một thread riêng. */
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "bgm");
        t.setDaemon(true);
        return t;
    });

    /** Bài đã đọc sẵn (preload) để lúc start không phải chờ đọc file. */
    private static final Map<String, WavFile.Sample> CACHE = new ConcurrentHashMap<>();

    /**
     * ÂM LƯỢNG NHẠC NỀN - chỗ duy nhất cần chỉnh (0 = im lặng, 1 = lớn nhất).
     * Áp dụng cho cả 4 bài dayTime / nightTime / dayRainTime / nightRainTime
     * và mọi lần gọi {@link #start(String)} không truyền âm lượng.
     */
    public static final double VOLUME = 1;

    /**
     * Số giây cuối bài được <b>trộn vào đầu bài</b> khi nạp, để điểm nối vòng liền mạch
     * (crossfade kiểu equal-power). Đặt {@code 0} để tắt và quay lại nối thô.
     * <p>
     * Vì sao cần: file nhạc nền thường kết thúc bằng đoạn nhỏ dần / tiếng vang tắt, còn đầu bài
     * lại vào thẳng - {@link Clip#loop(int)} nối hai chỗ đó thành một cú "gắt quãng". Trộn 0,5 s
     * cuối lên 0,5 s đầu khiến bài tự dài ra ở chỗ nối: đoạn đuôi vẫn nghe tiếp nhưng đồng thời
     * nhỏ dần trong lúc đầu bài lớn dần lên, nên vòng lặp không còn chỗ hụt.
     * <p>
     * Đây chính là "còn 0,5 s là nối lại", nhưng nối bằng crossfade chứ không cắt phũ (cắt phũ
     * sẽ nghe "cụp" vì mẫu cuối và mẫu đầu lệch nhau).
     */
    public static final double LOOP_CROSSFADE = 0.5;

    private static volatile double volume = VOLUME;
    private static volatile String current;      // bài đang phát, null = im lặng
    private static volatile Clip clip;           // line đang phát

    // ================================================================== API

    /** Phát lặp bài {@code name} với âm lượng hiện tại (khởi đầu là {@link #VOLUME}). */
    public static void start(String name) {
        start(name, volume);
    }

    /**
     * Phát lặp bài {@code name} với âm lượng 0..1.
     *
     * @param name tên file trong {@code sound/bgm/} (không cần đuôi .wav);
     *             null hoặc rỗng = tắt nhạc
     * @param vol  0 = im lặng, 1 = lớn nhất (ngoài khoảng này tự kẹp lại)
     */
    public static void start(String name, double vol) {
        double v = clamp(vol);
        volume = v;
        POOL.execute(() -> startNow(name, v));
    }

    /** Tắt nhạc nền (không làm gì nếu đang im lặng). */
    public static void stop() {
        POOL.execute(Bgm::stopNow);
    }

    /** Đổi âm lượng ngay khi đang phát; nhớ lại cho lần {@link #start(String)} sau. */
    public static void setVolume(double vol) {
        volume = clamp(vol);
        POOL.execute(() -> applyVolume(clip, volume));
    }

    /** Âm lượng đang dùng (0..1). */
    public static double volume() {
        return volume;
    }

    /** Tên bài đang phát, null nếu đang im lặng. */
    public static String current() {
        return current;
    }

    public static boolean isPlaying() {
        Clip c = clip;
        return c != null && c.isRunning();
    }

    /** Đọc sẵn một bài để {@link #start(String)} không phải chờ đọc file (dùng khi chuyển cảnh). */
    public static void preload(String name) {
        if (name == null || name.isEmpty()) return;
        POOL.execute(() -> sample(name));
    }

    /** Xoá cache các bài đã đọc sẵn; bài đang phát không bị ảnh hưởng. */
    public static void clearCache() {
        CACHE.clear();
    }

    // ================================================================== xử lý (thread "bgm")

    private static void startNow(String name, double vol) {
        if (name == null || name.isEmpty()) {
            stopNow();
            return;
        }
        if (name.equals(current) && clip != null && clip.isRunning()) {
            applyVolume(clip, vol);            // đang đúng bài: không restart -> không bị khựng
            return;
        }
        stopNow();
        WavFile.Sample s = sample(name);
        if (s == null) return;                 // thiếu file: im lặng, game vẫn chạy bình thường
        Clip c = null;
        try {
            c = AudioSystem.getClip();
            boolean hasGain = c.isControlSupported(FloatControl.Type.MASTER_GAIN);
            // Nếu mixer không chỉnh gain được thì scale mẫu ngay lúc mở
            byte[] data = hasGain ? s.pcm : WavFile.scale(s.pcm, s.format, (float) vol);
            c.open(s.format, data, 0, data.length);
            clip = c;
            current = name;
            applyVolume(c, vol);
            c.setFramePosition(0);
            c.loop(Clip.LOOP_CONTINUOUSLY);    // máy tự lặp mẫu trong bộ nhớ, không có khoảng lặng
        } catch (Throwable t) {
            close(c);                          // thiết bị bận / file lỗi: bỏ qua
            clip = null;
            current = null;
        }
    }

    private static void stopNow() {
        Clip c = clip;
        clip = null;
        current = null;
        close(c);
    }

    private static void close(Clip c) {
        if (c == null) return;
        try { c.stop(); } catch (Throwable ignored) { }
        try { c.close(); } catch (Throwable ignored) { }
    }

    /** Đặt âm lượng qua MASTER_GAIN (dB). Mixer không hỗ trợ thì âm lượng đã scale lúc mở. */
    private static void applyVolume(Clip c, double vol) {
        if (c == null) return;
        if (!c.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
        double db = vol <= 0.0001 ? -200 : 20 * Math.log10(vol);
        float value = (float) Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db));
        try {
            gain.setValue(value);
        } catch (Throwable ignored) {          // một số mixer từ chối giá trị biên
        }
    }

    private static WavFile.Sample sample(String name) {
        WavFile.Sample s = CACHE.get(name);
        if (s != null) return s;
        String n = name.endsWith(".wav") ? name.substring(0, name.length() - 4) : name;
        // Ưu tiên thư mục riêng cho nhạc nền, rồi tới thư mục con bất kỳ trong sound/
        s = WavFile.load(DIR + n + ".wav");
        if (s == null) s = WavFile.load("sound/" + n + ".wav");
        if (s != null) {
            s = loopable(s);          // nối sẵn điểm vòng lặp (crossfade) - xem LOOP_CROSSFADE
            CACHE.put(name, s);
        }
        return s;
    }

    /**
     * Chuẩn bị mẫu cho việc lặp: lấy {@link #LOOP_CROSSFADE} giây <b>cuối</b> trộn dần vào
     * {@link #LOOP_CROSSFADE} giây <b>đầu</b> rồi cắt đoạn cuối đó đi. Bài ngắn hơn 4 lần độ dài
     * crossfade thì tự giảm cho an toàn; định dạng không phải PCM 16-bit thì giữ nguyên.
     *
     * @return mẫu mới (dài hơn {@code s} đúng phần đã cắt) hoặc chính {@code s} nếu không xử lý
     */
    private static WavFile.Sample loopable(WavFile.Sample s) {
        if (LOOP_CROSSFADE <= 0 || s == null || s.pcm.length == 0) return s;
        if (s.format.getSampleSizeInBits() != 16) return s;              // chỉ xử lý PCM 16-bit
        int frame = s.format.getFrameSize();
        int frames = s.pcm.length / frame;
        int fade = (int) Math.round(s.format.getFrameRate() * LOOP_CROSSFADE);
        fade = Math.min(fade, frames / 4);                                // không bao giờ cắt quá 1/4 bài
        if (fade <= 0 || frames <= fade) return s;

        int keep = frames - fade;                                        // số frame của bản đã nối
        byte[] out = s.pcm.clone();
        int lo = s.format.isBigEndian() ? 1 : 0, hi = 1 - lo;            // vị trí byte thấp/cao của mẫu 16-bit
        for (int i = 0; i < fade; i++) {
            double t = (i + 1) / (double) fade;                          // 0 -> 1
            // Equal-power: căn bậc hai để tổng công suất không hụt ở giữa đoạn chuyển (nghe không bị "trống")
            double headGain = Math.sqrt(t);                              // đầu bài lớn dần
            double tailGain = Math.sqrt(1 - t);                          // đuôi bài nhỏ dần
            int head = i * frame;                                        // vị trí trong 0,5 s đầu
            int tail = (keep + i) * frame;                               // vị trí trong 0,5 s cuối
            for (int c = 0; c + 1 < frame; c += 2) {
                short h = (short) ((out[head + c + lo] & 0xFF) | (out[head + c + hi] << 8));
                short tl = (short) ((s.pcm[tail + c + lo] & 0xFF) | (s.pcm[tail + c + hi] << 8));
                int m = (int) Math.round(h * headGain + tl * tailGain);
                m = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, m));
                out[head + c + lo] = (byte) (m & 0xFF);
                out[head + c + hi] = (byte) (m >> 8);
            }
        }
        byte[] pcm = new byte[keep * frame];
        System.arraycopy(out, 0, pcm, 0, pcm.length);                    // bỏ hẳn đoạn đuôi đã trộn
        return new WavFile.Sample(pcm, s.format);
    }

    private static double clamp(double v) {
        if (Double.isNaN(v)) return 0.0;
        return Math.max(0.0, Math.min(1.0, v));
    }
}
