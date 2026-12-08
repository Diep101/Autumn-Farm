package farm.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Đọc file .wav trong thư mục {@code sound/} và chuẩn hoá về PCM 16-bit mono 22050 Hz.
 * Dùng chung cho {@link Sfx} (hiệu ứng ngắn) và {@link Bgm} (nhạc nền).
 * <p>
 * Java chỉ đọc trực tiếp được WAV/AU/AIFF; file stereo hay tần số khác vẫn chạy
 * nhưng sẽ được ép về định dạng chuẩn ở trên.
 */
final class WavFile {
    private WavFile() {}

    /** Tần số lấy mẫu dùng chung cho cả âm tổng hợp và file wav. */
    static final float RATE = 22050f;

    /** Định dạng chuẩn: PCM 16-bit, mono, 22050 Hz, little-endian. */
    static final AudioFormat PCM =
            new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, RATE, 16, 1, 2, RATE, false);

    /** Dữ liệu PCM đã sẵn sàng phát. */
    static final class Sample {
        final byte[] pcm;
        final AudioFormat format;

        Sample(byte[] pcm, AudioFormat format) {
            this.pcm = pcm;
            this.format = format;
        }
    }

    /**
     * Đọc file theo đường dẫn tương đối tính từ thư mục chạy game,
     * ví dụ {@code "sound/coin.wav"} hoặc {@code "sound/bgm/day.wav"}.
     *
     * @return {@code null} nếu không có file, file hỏng hoặc định dạng không đọc được
     */
    static Sample load(String relativePath) {
        InputStream raw = null;
        try {
            raw = open(relativePath);
            if (raw == null) return null;
            AudioInputStream src = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
            AudioInputStream use = src;
            if (!src.getFormat().matches(PCM) && AudioSystem.isConversionSupported(PCM, src.getFormat())) {
                use = AudioSystem.getAudioInputStream(PCM, src);       // ép về PCM mono 22050 Hz
            }
            AudioFormat format = use.getFormat();
            byte[] pcm = use.readAllBytes();
            use.close();
            if (use != src) src.close();
            return pcm.length == 0 ? null : new Sample(pcm, format);
        } catch (Throwable t) {
            return null;
        } finally {
            if (raw != null) {
                try { raw.close(); } catch (Exception ignored) { }
            }
        }
    }

    /** Mở file: ưu tiên trong classpath (khi đóng gói jar), rồi tới thư mục chạy game. */
    static InputStream open(String relativePath) {
        InputStream in = WavFile.class.getResourceAsStream("/" + relativePath);
        if (in != null) return in;
        Path p = Paths.get(relativePath);
        if (!Files.isRegularFile(p)) return null;
        try {
            return Files.newInputStream(p);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Nhân biên độ buffer PCM (8-bit hoặc 16-bit, little/big-endian) với âm lượng 0..1.
     * Trả về chính buffer khi volume = 1 (không cần copy).
     */
    static byte[] scale(byte[] pcm, AudioFormat format, float volume) {
        if (volume >= 1f) return pcm;
        byte[] out = pcm.clone();
        if (format.getSampleSizeInBits() == 16) {
            int lo = format.isBigEndian() ? 1 : 0, hi = 1 - lo;
            for (int i = 0; i + 1 < out.length; i += 2) {
                short s = (short) ((out[i + lo] & 0xFF) | (out[i + hi] << 8));
                s = (short) Math.round(s * volume);
                out[i + lo] = (byte) (s & 0xFF);
                out[i + hi] = (byte) (s >> 8);
            }
        } else {                                            // 8-bit: PCM signed trong Java
            for (int i = 0; i < out.length; i++) {
                int s = (int) Math.round(out[i] * volume);
                out[i] = (byte) Math.max(Byte.MIN_VALUE, Math.min(Byte.MAX_VALUE, s));
            }
        }
        return out;
    }
}
