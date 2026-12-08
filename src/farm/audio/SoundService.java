package farm.audio;

import farm.entity.Animal;
import farm.world.Zone;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Dịch vụ âm thanh cho những tiếng phải <b>tự quyết định thời điểm hoặc âm lượng</b>.
 * Mọi logic nằm gọn trong lớp này; nơi khác chỉ gọi 2 hàm:
 * <ul>
 *   <li>{@link #updateAnimals(double, double, java.util.List, double)} - tiếng gà / cừu / bò trong chuồng;</li>
 *   <li>{@link #footStep(double, boolean, boolean)} - tiếng bước chân của người chơi.</li>
 * </ul>
 * Các tiếng một lần vẫn nằm ở {@link Sfx} ({@code Sfx.openUi()}, {@code Sfx.toolSwap()}...).
 *
 * <h2>Tiếng động vật</h2>
 * <b>Nhịp kêu tỉ lệ với số con:</b> mỗi con giữ một đồng hồ riêng, hết giờ thì kêu rồi hẹn giờ
 * ngẫu nhiên mới trong khoảng {@code [minGap, maxGap]} của loài. Vì vậy 1 con kêu ít, 6 con kêu
 * gần gấp 6 lần - không cần đếm số con. Ngân sách toàn cảnh ({@link #ANIMAL_MIN_GAP},
 * {@link #ANIMAL_MAX_VOICES}) giữ cho nhiều chuồng cùng kêu mà không thành tiếng ồn.
 * <p>
 * <b>Âm lượng theo khoảng cách tới hàng rào:</b> mốc đo là <b>mép ngoài hàng rào</b> của chuồng
 * (hình chữ nhật), không phải tới từng con vật:
 * <pre>
 *   d = khoảng cách ngắn nhất từ người chơi tới mép ngoài hàng rào   (0 nếu đang đứng trong chuồng)
 *   R = AUDIBLE_TILES ô = 4 * 16 px
 *
 *   d = 0        -> volume = MAX_VOLUME của chuồng   (trong chuồng: MỌI vị trí đều như nhau)
 *   d >= R       -> volume = 0                       (xa hơn 4 ô: không nghe thấy)
 *   0 < d < R    -> volume = a * x²   với  x = 1 - d/R  và  a = MAX_VOLUME
 *                (viết theo khoảng cách tuyệt đối: volume = MAX_VOLUME - (MAX_VOLUME/R²) * d²)
 * </pre>
 * Tức hệ số <b>a phụ thuộc vào MAX_VOLUME</b> của từng chuồng, nên đổi {@link #maxVolume(Zone.Id)}
 * là cả đường cong to/nhỏ co giãn theo, không phải sửa công thức.
 * <p>
 * <b>Chưa có con vật nào thì im:</b> hàm chỉ chạy trên danh sách vật nuôi thật của thế giới, nên
 * chuồng chưa mở khoá / chưa mua con nào thì không có âm thanh (còn kiểm tra thêm {@code zone.unlocked}).
 * <p>
 * Âm thanh dùng lại các hàm sẵn có của gói: {@link WavFile#load(String)} (đọc {@code sound/Animal/*.wav}
 * và chuẩn hoá PCM mono 22050 Hz), {@link WavFile#scale(byte[], AudioFormat, float)} ("nướng" âm lượng
 * vào mẫu, không dùng {@code MASTER_GAIN} nên không đụng volume nhạc nền), {@link Sfx#isEnabled()}
 * (tắt âm thanh chung thì mọi tiếng ở đây cũng im). Mỗi mức âm lượng là một bản mẫu + một
 * {@link Clip} mở sẵn; file đọc một lần trên thread nền nên không chặn vòng lặp game.
 */
public final class SoundService {
    private SoundService() {}

    /** Kích thước một ô của thế giới (trùng {@code farm.core.Const.TILE}). */
    private static final double TILE = 16;

    // ================================================================== tiếng bước chân: chỉnh ở đây

    /** File tiếng bước chân, tính từ thư mục chạy game (cạnh {@code run.bat}). */
    private static final String FOOTSTEP_FILE = "sound/footStep.wav";

    /** Hai bước cách nhau bao lâu khi đi bộ (giây) - 0,40 s = 2,5 bước/giây ở tốc độ 64 pixel/giây. */
    private static final double WALK_INTERVAL = 0.40;

    /** Hai bước cách nhau khi chạy - 0,28 s = 3,57 bước/giây ở tốc độ 98 pixel/giây (mau hơn ~43%). */
    private static final double RUN_INTERVAL = 0.28;

    /** Âm lượng bước chân khi đi bộ (0..1) - nhỏ hơn các hiệu ứng khác để không lấn tiếng làm việc. */
    private static final double WALK_VOLUME = 0.20;

    /** Âm lượng bước chân khi chạy - nặng hơn đi bộ. */
    private static final double RUN_VOLUME = 0.55;

    /** Hai bước liên tiếp lệch nhau mức này (chân trái - chân phải) cho tự nhiên, không như máy đếm nhịp. */
    private static final double LEFT_RIGHT = 0.05;

    // ================================================================== tiếng động vật: chỉnh ở đây

    /**
     * Số ô tính từ <b>mép ngoài hàng rào</b> ra phía người chơi: xa hơn mốc này thì không nghe thấy gì.
     * Đây chính là R trong công thức a·x² ở đầu lớp.
     */
    private static final int AUDIBLE_TILES = 4;

    /**
     * Số mức âm lượng của tiếng động vật. Mỗi mức là một bản mẫu + một Clip mở sẵn, nên con số này
     * quyết định số Clip phải mở (8 mức × 11 file = 88 Clip, vẫn dưới giới hạn của máy).
     * <p>
     * Các mức chia đều theo <b>cảm nhận</b> (bậc 2: mức k phát ra biên độ (k/8)²) chứ không chia đều
     * biên độ, nhờ vậy vùng rất nhỏ ở rìa 3-4 ô vẫn có mức để phát (chia đều biên độ thì âm lượng
     * 0,04 nhỏ hơn nấc thấp nhất 0,125 và sẽ câm).
     */
    private static final int ANIMAL_STEPS = 8;

    /** Hai tiếng động vật liên tiếp (bất kể chuồng nào) không sát nhau hơn mức này (giây). */
    private static final double ANIMAL_MIN_GAP = 0.45;

    /** Số tiếng động vật được kêu chồng lên nhau (tiếng bò dài tới 1,8 s nên phải chặn). */
    private static final int ANIMAL_MAX_VOICES = 2;

    // ---- MAX_VOLUME của từng chuồng ------------------------------------------------------

    /**
     * <b>MAX_VOLUME của từng chuồng</b> (0..1): âm lượng nghe được khi <b>đứng trong chuồng</b>, và
     * cũng chính là hệ số <b>a</b> trong công thức a·x² ở đầu lớp - sửa 3 số này là cả đường cong
     * to/nhỏ ngoài hàng rào co giãn theo, không phải sửa công thức.
     * <p>
     * Bò kêu tiếng trầm, vang nên để to nhất; gà tiếng ngắn, kêu nhiều nên để nhỏ nhất.
     */
    private static final double MAX_VOLUME_COOP = 0.55;     // chuồng gà
    private static final double MAX_VOLUME_SHEEP = 0.62;    // bãi chăn cừu
    private static final double MAX_VOLUME_BARN = 0.30;     // chuồng bò

    /** Bộ tiếng của gà: 2 tiếng "cục" ngắn (0,22 / 0,28 s) và 1 chuỗi "cục cục" dài (0,99 s) hiếm hơn. */
    private static final VoiceSet CHICKEN = new VoiceSet(
            new String[]{"chicken2", "chicken1", "chicken3"},
            new double[]{0.45, 0.40, 0.15}, 3.5, 8.0);

    /** Bộ tiếng của cừu: 5 file, tiếng ngắn kêu nhiều hơn tiếng dài. */
    private static final VoiceSet SHEEP = new VoiceSet(
            new String[]{"sheep4", "sheep3", "sheep2", "sheep5", "sheep1"},
            new double[]{0.30, 0.25, 0.20, 0.15, 0.10}, 7.0, 15.0);

    /** Bộ tiếng của bò: 3 file đều dài (1,3-1,8 s) nên nhịp thưa nhất. */
    private static final VoiceSet COW = new VoiceSet(
            new String[]{"cow1", "cow3", "cow2"},
            new double[]{0.40, 0.30, 0.30}, 9.0, 18.0);

    // ================================================================== hạ tầng chung

    private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sound-service");
        t.setDaemon(true);
        return t;                                    // thread nền: không giữ game sống
    });

    /** Các tiếng đọc từ file: khoá = đường dẫn trong {@code sound/} không đuôi (vd {@code Animal/cow1}). */
    private static final Map<String, Sound> SOUNDS = new ConcurrentHashMap<>();

    /** Tiếng bước chân - để riêng vì còn phải đếm nhịp; {@code null} khi chưa đọc xong file. */
    private static volatile Sound footStep;

    /** Thời gian còn lại tới tiếng bước chân kế tiếp (giây); <= 0 = kêu ở khung hình này. */
    private static double wait;

    /** Tiếng kế tiếp là chân trái? - đổi sau mỗi bước để hai tiếng liền nhau lệch âm lượng. */
    private static boolean leftFoot;

    /** Đồng hồ riêng của tiếng động vật (giây), chỉ chạy khi đang chơi. */
    private static double clock;

    /** Mốc kết thúc của các tiếng động vật đang kêu - để biết có bao nhiêu tiếng chồng nhau. */
    private static final List<Double> ENDS = new ArrayList<>();

    /** Lần kêu gần nhất của bất kỳ con vật nào (giây). */
    private static double lastAt = -99;

    /** Trạng thái kêu của từng con: hẹn giờ + file vừa kêu. */
    private static final Map<Animal, Voice> VOICES = new WeakHashMap<>();

    private static final Random RND = new Random();

    static {
        // Lần đầu lớp được dùng (bước chân đầu tiên hoặc tiếng động vật đầu tiên) là bắt đầu đọc file
        // ở thread nền ngay, không đợi tới lúc phát mới đọc -> không có khựng hình.
        LOADER.execute(SoundService::preload);
    }

    // ================================================================== API

    /**
     * Cập nhật tiếng động vật - gọi mỗi khung hình khi đang chơi (trong {@code Game.updatePlay}).
     * <p>
     * Hàm tự lo cả 3 việc: <b>nhịp kêu</b> (mỗi con một đồng hồ, nên càng nhiều con càng nhiều tiếng),
     * <b>âm lượng</b> (theo khoảng cách tới hàng rào, trong chuồng thì mọi vị trí như nhau) và
     * <b>ngân sách chống ồn</b> (không quá {@link #ANIMAL_MIN_GAP} một tiếng, tối đa
     * {@link #ANIMAL_MAX_VOICES} tiếng chồng nhau).
     *
     * @param px      toạ độ x của người chơi (pixel thế giới)
     * @param py      toạ độ y của người chơi (pixel thế giới)
     * @param animals danh sách vật nuôi hiện có; rỗng = chưa mua con nào -> im hoàn toàn
     * @param dt      thời gian khung hình (giây)
     */
    public static void updateAnimals(double px, double py, List<Animal> animals, double dt) {
        if (!Sfx.isEnabled()) return;                       // người chơi tắt âm thanh chung
        if (animals == null || animals.isEmpty()) return;    // chuồng chưa có con nào -> không có tiếng
        clock += dt;
        ENDS.removeIf(end -> end <= clock);                  // dọn các tiếng đã kêu xong

        Voice ready = null;
        Animal readyAnimal = null;
        double bestVolume = 0;
        for (Animal a : animals) {
            if (a == null || !a.zone.unlocked) continue;     // chuồng chưa mở khoá -> im
            Voice v = voice(a);
            v.next -= dt;
            if (v.next > 0) continue;                        // con này chưa tới nhịp
            double volume = volumeFor(a, px, py);
            if (volume <= 0) {                               // đang ở ngoài tầm nghe: hẹn lại ngắn để vào gần là kêu sớm
                v.next = 0.2 + RND.nextDouble() * 0.4;
                continue;
            }
            // Tạm hẹn lại ngắn: con nào không được chọn ở khung hình này (nhường cho tiếng to hơn hoặc
            // ngân sách đang bận) sẽ thử lại sau 0,15-0,5 s, không "đứng chờ" mãi làm nhịp kêu dày lên.
            v.next = 0.15 + RND.nextDouble() * 0.35;
            if (volume > bestVolume) {                       // cùng lúc nhiều con tới nhịp: ưu tiên tiếng to nhất
                bestVolume = volume;
                ready = v;
                readyAnimal = a;
            }
        }
        if (ready == null) return;                           // không con nào tới nhịp
        boolean busy = clock - lastAt < ANIMAL_MIN_GAP       // ngân sách: hai tiếng bất kỳ không quá sát
                || ENDS.size() >= ANIMAL_MAX_VOICES;        // hoặc đang có quá nhiều tiếng chồng nhau
        if (!busy && speak(readyAnimal, bestVolume)) {
            lastAt = clock;
            ready.next = voicesOf(readyAnimal.kind).gap(RND);            // nhịp mới của con này
        }
    }

    /**
     * Cập nhật tiếng bước chân - gọi mỗi khung hình ở chỗ xử lý di chuyển / chạy của nhân vật.
     *
     * @param dt      thời gian của khung hình (giây) - dùng để đếm nhịp bước
     * @param moving  khung hình này nhân vật có <b>thực sự nhích đi</b> không; {@code false} thì
     *                không kêu và bước kế tiếp sẽ kêu ngay khi bắt đầu đi lại
     * @param running đang chạy (giữ Shift) -> bước mau hơn và to hơn
     */
    public static void footStep(double dt, boolean moving, boolean running) {
        if (!Sfx.isEnabled()) {         // người chơi đã tắt âm thanh chung
            wait = 0;
            return;
        }
        if (!moving) {                  // đứng yên / bị chặn / đang vung công cụ
            wait = 0;                   // đi tiếp là nghe tiếng bước ngay, không phải chờ hết nhịp cũ
            return;
        }
        wait -= dt;
        if (wait > 0) return;           // chưa tới nhịp bước
        wait = running ? RUN_INTERVAL : WALK_INTERVAL;
        Sound s = footStep;
        if (s == null) return;          // file chưa đọc xong (vài chục ms đầu) -> bỏ qua tiếng này
        leftFoot = !leftFoot;           // đổi chân mỗi bước cho âm lượng hai tiếng liền nhau hơi khác
        s.start(level((running ? RUN_VOLUME : WALK_VOLUME) + (leftFoot ? -LEFT_RIGHT : LEFT_RIGHT)));
    }

    // ================================================================== âm lượng theo khoảng cách

    /**
     * Âm lượng của một con vật tại vị trí người chơi - công thức a·x² ở đầu lớp.
     * <p>
     * Mốc đo là <b>mép ngoài hàng rào</b>: đứng trong chuồng (hoặc trên hàng rào) thì d = 0 nên
     * mọi vị trí đều nghe như nhau, đúng yêu cầu; ra ngoài thì nhỏ dần và tắt hẳn ở
     * {@link #AUDIBLE_TILES} ô.
     *
     * @return 0..MAX_VOLUME của chuồng; 0 = ngoài tầm nghe
     */
    private static double volumeFor(Animal a, double px, double py) {
        Zone z = a.zone;
        double left = (z.ix - 1) * TILE;                 // mép ngoài hàng rào (hàng rào chiếm 1 ô quanh chuồng)
        double top = (z.iy - 1) * TILE;
        double right = (z.ix + z.iw) * TILE;
        double bottom = (z.iy + z.ih) * TILE;
        double dx = Math.max(left - px, Math.max(0, px - right));
        double dy = Math.max(top - py, Math.max(0, py - bottom));
        double d = Math.hypot(dx, dy);                   // 0 = đang ở trong chuồng / trên hàng rào
        double range = AUDIBLE_TILES * TILE;             // R: 4 ô
        if (d >= range) return 0;                        // xa hơn 4 ô -> không nghe
        double x = 1 - d / range;                        // 1 tại hàng rào -> 0 tại mốc 4 ô
        return maxVolume(z.id) * x * x;                  // a·x² với a = MAX_VOLUME của chuồng
    }

    /**
     * Lấy MAX_VOLUME của chuồng theo {@code Zone.Id}. Ba giá trị thật nằm ở khối
     * "tiếng động vật: chỉnh ở đây" ({@link #MAX_VOLUME_COOP}, {@link #MAX_VOLUME_SHEEP},
     * {@link #MAX_VOLUME_BARN}) - sửa ở đó, hàm này chỉ là bảng tra.
     */
    private static double maxVolume(Zone.Id pen) {
        switch (pen) {
            case COOP: return MAX_VOLUME_COOP;
            case SHEEP: return MAX_VOLUME_SHEEP;
            case BARN: return MAX_VOLUME_BARN;
            default: return MAX_VOLUME_COOP;
        }
    }

    // ================================================================== phát tiếng động vật

    /**
     * Kêu một tiếng của con vật {@code a} ở âm lượng {@code volume} (đã tính theo khoảng cách).
     *
     * @return {@code false} nếu chưa phát được (file còn đang đọc ở thread nền) để nơi gọi thử lại sớm
     */
    private static boolean speak(Animal a, double volume) {
        int band = band(volume);
        if (band <= 0) return false;
        Voice v = VOICES.get(a);
        String file = voicesOf(a.kind).pick(v == null ? null : v.last, RND);   // tránh lặp y hệt hai lần liền
        Sound s = sound("Animal/" + file);
        if (s == null) return false;                                 // file đang được đọc ở thread nền
        if (v != null) v.last = file;
        s.start(band);
        ENDS.add(clock + s.seconds());                               // giữ chỗ trong ngân sách chồng tiếng
        return true;
    }

    /** Bộ tiếng của một loài. */
    private static VoiceSet voicesOf(Animal.Kind kind) {
        switch (kind) {
            case CHICKEN: return CHICKEN;
            case SHEEP: return SHEEP;
            default: return COW;
        }
    }

    /** Trạng thái kêu của một con vật - tách khỏi lớp {@code Animal} để không phải sửa nó. */
    private static Voice voice(Animal a) {
        Voice v = VOICES.get(a);
        if (v != null) return v;
        v = new Voice(0.3 + RND.nextDouble() * 2.5);                 // lệch pha lúc mới vào game
        VOICES.put(a, v);
        return v;
    }

    /**
     * Mức âm lượng 1..ANIMAL_STEPS (0 = tắt), chọn theo căn bậc hai để các nấc chia đều theo cảm nhận:
     * mức k tương ứng âm lượng (k/8)².
     */
    private static int band(double volume) {
        double v = Math.max(0.0, Math.min(1.0, volume));
        return (int) Math.round(Math.sqrt(v) * ANIMAL_STEPS);
    }

    /** Lấy tiếng theo khoá; chưa có thì đọc file + mở sẵn mọi mức ở thread nền rồi trả {@code null}. */
    private static Sound sound(String key) {
        Sound s = SOUNDS.get(key);
        if (s != null) return s;
        LOADER.execute(() -> {
            Sound made = build(key);
            for (int b = 1; b <= ANIMAL_STEPS; b++) made.warm(b);     // mở sẵn 6 mức -> lúc phát không phải chờ
        });
        return null;
    }

    /** Đọc {@code sound/}<b>key</b>{@code .wav} đúng một lần; thiếu file thì là tiếng rỗng (im lặng). */
    private static Sound build(String key) {
        Sound s = SOUNDS.get(key);
        if (s != null) return s;
        synchronized (SoundService.class) {
            s = SOUNDS.get(key);
            if (s == null) {
                WavFile.Sample sample = WavFile.load("sound/" + key + ".wav");
                if (sample == null) sample = new WavFile.Sample(new byte[0], WavFile.PCM);
                s = new Sound(sample, ANIMAL_STEPS, 1, true);     // nấc theo cảm nhận cho âm lượng liên tục
                SOUNDS.put(key, s);
            }
        }
        return s;
    }

    // ================================================================== nạp file bước chân

    /**
     * Đọc {@code sound/footStep.wav} (thiếu file thì tự tổng hợp tiếng "bịch") rồi mở sẵn Clip
     * ở cả 4 mức âm lượng sẽ dùng: đi bộ / chạy, chân trái / chân phải.
     */
    private static void preload() {
        Sound s = loadFootStep();
        s.warm(level(WALK_VOLUME - LEFT_RIGHT));
        s.warm(level(WALK_VOLUME + LEFT_RIGHT));
        s.warm(level(RUN_VOLUME - LEFT_RIGHT));
        s.warm(level(RUN_VOLUME + LEFT_RIGHT));
    }

    /** Đọc file bước chân đúng một lần; có thread khác đang đọc thì chờ rồi dùng lại kết quả. */
    private static Sound loadFootStep() {
        Sound s = footStep;
        if (s != null) return s;
        synchronized (SoundService.class) {
            s = footStep;
            if (s == null) {
                WavFile.Sample sample = WavFile.load(FOOTSTEP_FILE);
                if (sample == null) sample = new WavFile.Sample(synth(), WavFile.PCM);
                s = new Sound(sample, 20, 2, false);              // bước chân: mức chia đều biên độ
                footStep = s;
            }
        }
        return s;
    }

    /** Mức âm lượng của tiếng bước chân: 1..20 (bước 5%), 0 = tắt. */
    private static int level(double volume) {
        return (int) Math.round(Math.max(0.0, Math.min(1.0, volume)) * 20);
    }

    /** Tổng hợp một tiếng "bịch" trầm ~80 ms, dùng khi thiếu {@code sound/footStep.wav}. */
    private static byte[] synth() {
        float rate = WavFile.RATE;
        int n = (int) (rate * 0.08);
        byte[] buf = new byte[n * 2];
        for (int i = 0; i < n; i++) {
            double env = Math.pow(1.0 - (double) i / n, 2);      // tắt rất nhanh -> nghe như bàn chân đạp đất
            short v = (short) (Math.sin(2 * Math.PI * 110 * i / rate) * env * 45 * 256);
            buf[2 * i] = (byte) (v & 0xFF);
            buf[2 * i + 1] = (byte) (v >> 8);
        }
        return buf;
    }

    // ================================================================== dữ liệu nhỏ

    /** Trạng thái kêu của một con vật. */
    private static final class Voice {
        double next;            // giây còn lại tới tiếng kế tiếp
        String last;            // file vừa kêu

        Voice(double next) {
            this.next = next;
        }
    }

    /** Bộ tiếng của một loài: file trong {@code sound/Animal/}, trọng số, và nhịp kêu. */
    private static final class VoiceSet {
        final String[] files;
        final double[] cumulative;      // trọng số cộng dồn 0..1
        final double minGap, maxGap;

        VoiceSet(String[] files, double[] weights, double minGap, double maxGap) {
            this.files = files;
            this.cumulative = new double[weights.length];
            double sum = 0;
            for (int i = 0; i < weights.length; i++) {
                sum += weights[i];
                cumulative[i] = sum;
            }
            for (int i = 0; i < cumulative.length; i++) cumulative[i] /= sum;
            this.minGap = minGap;
            this.maxGap = maxGap;
        }

        /** Bốc một file theo trọng số, tránh trùng đúng file vừa kêu. */
        String pick(String last, Random rnd) {
            String file = files[files.length - 1];
            for (int tryCount = 0; tryCount < 3; tryCount++) {
                double t = rnd.nextDouble();
                for (int i = 0; i < cumulative.length; i++) {
                    if (t <= cumulative[i]) {
                        file = files[i];
                        break;
                    }
                }
                if (!file.equals(last) || files.length == 1) break;
            }
            return file;
        }

        /** Hẹn giờ cho tiếng kế tiếp của con này. */
        double gap(Random rnd) {
            return minGap + rnd.nextDouble() * (maxGap - minGap);
        }
    }

    // ================================================================== một tiếng ngắn

    /**
     * Dữ liệu PCM của một tiếng + các Clip đã mở sẵn để phát lại ngay.
     * <p>
     * Âm lượng được <b>"nướng" thẳng vào mẫu</b> (không dùng {@code MASTER_GAIN}) nên mỗi mức
     * âm lượng có bộ mẫu + Clip riêng: phát tiếng này không thể làm to/nhỏ tiếng khác hay nhạc nền.
     */
    private static final class Sound {
        final byte[] pcm;                                   // mẫu gốc ở âm lượng 1
        final AudioFormat format;
        final int steps;                                    // số mức âm lượng (1..steps)
        final int copies;                                    // số bản sao được kêu chồng
        final boolean perceptual;                            // true: nấc chia theo cảm nhận (bậc 2)
        private final Map<Integer, List<Clip>> clips = new HashMap<>();    // mức -> Clip đã mở
        private final Map<Integer, byte[]> buffers = new HashMap<>();      // mức -> mẫu đã scale
        private int next;

        Sound(WavFile.Sample s, int steps, int copies, boolean perceptual) {
            this.pcm = s.pcm;
            this.format = s.format;
            this.steps = Math.max(1, steps);
            this.copies = Math.max(1, copies);
            this.perceptual = perceptual;
        }

        /** Độ dài tiếng (giây) - để tính mốc kết thúc, biết đang có mấy tiếng chồng. */
        double seconds() {
            if (pcm.length == 0) return 0;
            return pcm.length / (double) format.getFrameSize() / format.getFrameRate();
        }

        /** Mở sẵn 1 Clip ở mức âm lượng {@code band} để lần phát đầu ở mức đó không phải chờ. */
        synchronized void warm(int band) {
            if (pcm.length == 0 || band <= 0) return;
            List<Clip> list = clips(band);
            if (!list.isEmpty()) return;
            try {
                Clip c = AudioSystem.getClip();
                byte[] d = data(band);
                c.open(format, d, 0, d.length);
                list.add(c);
            } catch (Throwable ignored) {
                // máy không có thiết bị âm thanh / thiết bị bận: bỏ qua, game vẫn chạy
            }
        }

        synchronized void start(int band) {
            if (pcm.length == 0 || band <= 0) return;
            List<Clip> list = clips(band);
            Clip clip = pick(list, data(band));
            if (clip == null) return;
            clip.stop();
            clip.setFramePosition(0);
            clip.start();                    // không block, không cần thread riêng cho từng tiếng
        }

        /** Clip rảnh -> dùng; chưa đủ bản sao -> mở thêm; hết -> dùng lại bản cũ. */
        private Clip pick(List<Clip> list, byte[] data) {
            for (Clip c : list) if (!c.isRunning()) return c;
            if (list.size() < copies) {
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

        private List<Clip> clips(int band) {
            return clips.computeIfAbsent(band, k -> new ArrayList<>(copies));
        }

        /** Mẫu PCM đã nhân âm lượng của mức {@code band}; mức cao nhất dùng thẳng mẫu gốc. */
        private byte[] data(int band) {
            return buffers.computeIfAbsent(band, k -> {
                if (k >= steps) return pcm;
                double x = k / (double) steps;                 // 0..1
                return WavFile.scale(pcm, format, (float) (perceptual ? x * x : x));
            });
        }
    }
}
